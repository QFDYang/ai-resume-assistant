package com.airesume.async;

import com.airesume.domain.dto.ReportSchema;
import com.airesume.domain.entity.AssessmentReport;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.ResumeMapper;
import com.airesume.service.AssessmentJobService;
import com.airesume.service.NotificationService;
import com.airesume.service.ai.Assessor;
import com.airesume.service.ai.KeywordBaseline;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AssessmentTask {
    private final AssessmentJobService assessmentJobs;
    private final ResumeMapper resumeMapper;
    private final JobTargetMapper targetMapper;
    private final Assessor assessor;
    private final KeywordBaseline keywordBaseline;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @Async("virtualTaskExecutor")
    public void run(Long reportId) {
        AssessmentReport report = assessmentJobs.claim(reportId);
        if (report == null) {
            return;
        }

        ReportSchema schema;
        boolean fallback = false;
        try {
            Resume resume = resumeMapper.selectById(report.getResumeId());
            JobTarget target = targetMapper.selectById(report.getTargetId());
            if (!AssessmentJobService.isResumeReady(resume) || target == null) {
                fail(report, "简历未解析完成或目标职位已不存在");
                return;
            }

            String parsedJson = resume.getParsedJson();
            String jd = target.getJdText();
            try {
                schema = assessor.assess(parsedJson, jd, report.getUserId());
            } catch (Exception aiError) {
                log.warn("AI 评估失败，使用关键词基线, reportId={}", reportId, aiError);
                schema = keywordBaseline.baseline(parsedJson, jd);
                fallback = true;
            }
            String matchJson = objectMapper.writeValueAsString(schema);
            if (!assessmentJobs.succeed(reportId, schema.getScore(), matchJson, fallback)) {
                return;
            }
        } catch (Exception e) {
            log.error("评估报告生成或保存失败, reportId={}", reportId, e);
            fail(report, "暂时无法生成评估报告，请稍后重试");
            return;
        }

        String title = fallback ? "评估报告完成（基线结果）" : "评估报告完成";
        String content = "匹配度评分：" + schema.getScore() + "分" +
                (fallback ? "（关键词匹配降级结果，建议重试）" : "");
        notify(report, "REPORT_DONE", title, content);
    }

    private void fail(AssessmentReport report, String message) {
        if (assessmentJobs.failRunning(report.getId(), message)) {
            notify(report, "REPORT_FAILED", "评估报告生成失败", message);
        }
    }

    private void notify(AssessmentReport report, String type, String title, String content) {
        try {
            notificationService.notify(report.getUserId(), type, title, content);
        } catch (Exception e) {
            log.warn("评估通知发送失败, reportId={}", report.getId(), e);
        }
    }
}