package com.airesume.service;

import com.airesume.common.BizException;
import com.airesume.domain.entity.AssessmentReport;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.AssessmentQuotaMapper;
import com.airesume.mapper.AssessmentReportMapper;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.ResumeMapper;
import com.airesume.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AssessmentJobService {
    private final UserMapper userMapper;
    private final ResumeMapper resumeMapper;
    private final JobTargetMapper targetMapper;
    private final AssessmentReportMapper reportMapper;
    private final AssessmentQuotaMapper quotaMapper;

    public record Submission(Long id, String status, boolean created) {}

    @Transactional
    public Submission submit(Long uid, Long resumeId, Long targetId) {
        // 串行化同一用户的去重与配额检查，不在锁内执行 AI 调用。
        if (userMapper.lockForAssessment(uid) == null) {
            throw new BizException(401, "账户不存在，请重新登录");
        }
        Resume resume = resumeMapper.selectById(resumeId);
        if (resume == null || !uid.equals(resume.getUserId())) {
            throw new BizException(404, "简历不存在");
        }
        JobTarget target = targetMapper.selectById(targetId);
        if (target == null || !uid.equals(target.getUserId())) {
            throw new BizException(404, "目标职位不存在");
        }
        if (!resumeId.equals(target.getResumeId())) {
            throw new BizException(422, "目标职位与简历不匹配");
        }

        AssessmentReport active = reportMapper.selectOne(new LambdaQueryWrapper<AssessmentReport>()
                .eq(AssessmentReport::getUserId, uid)
                .eq(AssessmentReport::getResumeId, resumeId)
                .eq(AssessmentReport::getTargetId, targetId)
                .in(AssessmentReport::getStatus, "PENDING", "RUNNING")
                .orderByAsc(AssessmentReport::getId)
                .last("LIMIT 1"));
        if (active != null) {
            return new Submission(active.getId(), active.getStatus(), false);
        }
        if (!isResumeReady(resume)) {
            throw new BizException(422, "简历尚未解析完成或没有可用内容，请先完成解析");
        }

        LocalDate quotaDay = LocalDate.now();
        if (quotaMapper.getUsage(uid, quotaDay).occupied() >= QuotaService.ASSESS_DAILY_LIMIT) {
            throw new BizException(429, "今日评估额度已用完或被进行中的任务占用（上限 "
                    + QuotaService.ASSESS_DAILY_LIMIT + " 次）");
        }
        AssessmentReport report = new AssessmentReport();
        report.setUserId(uid);
        report.setResumeId(resumeId);
        report.setTargetId(targetId);
        report.setStatus("PENDING");
        reportMapper.insert(report);
        quotaMapper.reserve(report.getId(), uid, quotaDay);
        return new Submission(report.getId(), report.getStatus(), true);
    }

    public static boolean isResumeReady(Resume resume) {
        return resume != null && "DONE".equals(resume.getParseStatus())
                && resume.getParsedJson() != null && !resume.getParsedJson().isBlank();
    }

    @Transactional
    public AssessmentReport claim(Long reportId) {
        AssessmentReport report = reportMapper.selectByIdForUpdate(reportId);
        if (report == null || !"PENDING".equals(report.getStatus())) {
            return null;
        }
        report.setStatus("RUNNING");
        reportMapper.updateById(report);
        return report;
    }

    @Transactional
    public boolean succeed(Long reportId, Integer score, String matchJson, boolean fallback) {
        AssessmentReport report = reportMapper.selectByIdForUpdate(reportId);
        if (report == null || !"RUNNING".equals(report.getStatus())) {
            return false;
        }
        report.setScore(score);
        report.setMatchJson(matchJson);
        report.setIsFallback(fallback);
        report.setStatus("DONE");
        reportMapper.updateById(report);
        quotaMapper.settle(reportId, "USED");
        return true;
    }

    @Transactional
    public boolean failRunning(Long reportId, String message) {
        return fail(reportId, "RUNNING", message);
    }

    @Transactional
    public void failDispatch(Long reportId) {
        fail(reportId, "PENDING", "评估任务未能提交，请稍后重试");
    }

    private boolean fail(Long reportId, String expectedStatus, String message) {
        AssessmentReport report = reportMapper.selectByIdForUpdate(reportId);
        if (report == null || !expectedStatus.equals(report.getStatus())) {
            return false;
        }
        report.setStatus("FAILED");
        report.setError(message);
        reportMapper.updateById(report);
        quotaMapper.settle(reportId, "RELEASED");
        return true;
    }

    @Transactional
    public void delete(Long reportId, Long uid) {
        AssessmentReport report = reportMapper.selectByIdForUpdate(reportId);
        if (report == null || !uid.equals(report.getUserId())) {
            throw new BizException(404, "评估报告不存在");
        }
        if ("PENDING".equals(report.getStatus()) || "RUNNING".equals(report.getStatus())) {
            throw new BizException(422, "评估正在进行，请在结束后删除报告");
        }
        reportMapper.deleteById(reportId);
    }
}
