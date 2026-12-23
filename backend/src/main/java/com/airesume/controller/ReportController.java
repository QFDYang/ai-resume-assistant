package com.airesume.controller;

import com.airesume.async.AssessmentTask;
import com.airesume.common.BizException;
import com.airesume.common.R;
import com.airesume.domain.dto.AssessmentReportVo;
import com.airesume.domain.dto.ReportCreateDto;
import com.airesume.domain.entity.AssessmentReport;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.AssessmentReportMapper;
import com.airesume.mapper.ResumeMapper;
import com.airesume.security.CurrentUserId;
import com.airesume.service.AssessmentJobService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.RejectedExecutionException;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {
    private final AssessmentReportMapper reportMapper;
    private final ResumeMapper resumeMapper;
    private final AssessmentJobService assessmentJobs;
    private final AssessmentTask assessmentTask;

    @PostMapping
    public R<?> create(@RequestBody @Valid ReportCreateDto dto,
                       @CurrentUserId Long uid) {
        var submission = assessmentJobs.submit(uid, dto.getResumeId(), dto.getTargetId());
        if (submission.created()) {
            try {
                // submit 返回时事务已经提交，异步任务可以读到报告和预约。
                assessmentTask.run(submission.id());
            } catch (RejectedExecutionException e) {
                assessmentJobs.failDispatch(submission.id());
                throw new BizException(503, "评估服务繁忙，请稍后重试");
            }
        }
        return R.ok(Map.of("id", submission.id(), "status", submission.status()));
    }

    @GetMapping("/{id}")
    public R<?> get(@PathVariable Long id, @CurrentUserId Long uid) {
        AssessmentReport report = reportMapper.selectById(id);
        if (report == null || !report.getUserId().equals(uid)) {
            throw new BizException(404, "评估报告不存在");
        }
        return R.ok(toVo(report));
    }

    @GetMapping
    public R<?> list(@RequestParam Long resumeId, @CurrentUserId Long uid) {
        Resume resume = resumeMapper.selectById(resumeId);
        if (resume == null || !resume.getUserId().equals(uid)) {
            throw new BizException(404, "简历不存在");
        }

        List<AssessmentReport> reports = reportMapper.selectList(
                new LambdaQueryWrapper<AssessmentReport>()
                        .eq(AssessmentReport::getResumeId, resumeId)
                        .orderByDesc(AssessmentReport::getCreatedAt));
        List<AssessmentReportVo> vos = reports.stream().map(this::toVo).toList();
        return R.ok(vos);
    }

    @DeleteMapping("/{id}")
    public R<?> delete(@PathVariable Long id, @CurrentUserId Long uid) {
        assessmentJobs.delete(id, uid);
        return R.ok();
    }

    private AssessmentReportVo toVo(AssessmentReport report) {
        AssessmentReportVo vo = new AssessmentReportVo();
        vo.setId(report.getId());
        vo.setResumeId(report.getResumeId());
        vo.setTargetId(report.getTargetId());
        vo.setScore(report.getScore());
        vo.setMatchJson(report.getMatchJson());
        vo.setStatus(report.getStatus());
        vo.setIsFallback(report.getIsFallback());
        vo.setCreatedAt(report.getCreatedAt());
        vo.setUpdatedAt(report.getUpdatedAt());
        return vo;
    }
}