package com.airesume.service;

import com.airesume.async.AssessmentTask;
import com.airesume.common.BizException;
import com.airesume.controller.ReportController;
import com.airesume.domain.dto.ReportCreateDto;
import com.airesume.domain.dto.ReportSchema;
import com.airesume.domain.entity.AssessmentReport;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.AssessmentReportMapper;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.ResumeMapper;
import com.airesume.service.ai.Assessor;
import com.airesume.service.ai.KeywordBaseline;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.RejectedExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AssessmentFlowTest {
    private final AssessmentJobService jobs = mock(AssessmentJobService.class);
    private final ResumeMapper resumes = mock(ResumeMapper.class);
    private final JobTargetMapper targets = mock(JobTargetMapper.class);
    private final Assessor assessor = mock(Assessor.class);
    private final KeywordBaseline baseline = mock(KeywordBaseline.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final AssessmentTask worker = new AssessmentTask(jobs, resumes, targets, assessor, baseline,
            new ObjectMapper(), notifications);

    @Test
    void dispatchesOnlyTheNewSubmission() {
        AssessmentTask dispatcher = mock(AssessmentTask.class);
        var controller = new ReportController(mock(AssessmentReportMapper.class), resumes, jobs, dispatcher);
        when(jobs.submit(1L, 2L, 3L)).thenReturn(
                new AssessmentJobService.Submission(4L, "PENDING", true),
                new AssessmentJobService.Submission(4L, "RUNNING", false));

        assertEquals(Map.of("id", 4L, "status", "PENDING"), controller.create(createDto(), 1L).getData());
        assertEquals(Map.of("id", 4L, "status", "RUNNING"), controller.create(createDto(), 1L).getData());
        verify(dispatcher).run(4L);
    }

    @Test
    void handlesExecutorRejection() {
        AssessmentTask dispatcher = mock(AssessmentTask.class);
        var controller = new ReportController(mock(AssessmentReportMapper.class), resumes, jobs, dispatcher);
        when(jobs.submit(1L, 2L, 3L)).thenReturn(new AssessmentJobService.Submission(4L, "PENDING", true));
        doThrow(RejectedExecutionException.class).when(dispatcher).run(4L);
        assertEquals(503, assertThrows(BizException.class, () -> controller.create(createDto(), 1L)).getCode());
        verify(jobs).failDispatch(4L);
    }

    @Test
    void skipsModelWhenReportWasAlreadyClaimed() {
        worker.run(4L);
        verifyNoInteractions(resumes, targets, assessor, baseline, notifications);
    }

    @Test
    void settlesNormalReportBeforeNotifying() {
        stubReadyJob();
        when(assessor.assess("{}", "JD", 1L)).thenReturn(schema(80));
        when(jobs.succeed(eq(4L), eq(80), anyString(), eq(false))).thenReturn(true);

        worker.run(4L);
        var order = inOrder(jobs, notifications);
        order.verify(jobs).succeed(eq(4L), eq(80), anyString(), eq(false));
        order.verify(notifications).notify(eq(1L), eq("REPORT_DONE"), anyString(), anyString());
        verifyNoInteractions(baseline);
    }

    @Test
    void settlesBaselineResultWhenAiFails() {
        stubReadyJob();
        when(assessor.assess("{}", "JD", 1L)).thenThrow(IllegalStateException.class);
        when(baseline.baseline("{}", "JD")).thenReturn(schema(60));
        when(jobs.succeed(eq(4L), eq(60), anyString(), eq(true))).thenReturn(true);

        worker.run(4L);
        verify(jobs).succeed(eq(4L), eq(60), anyString(), eq(true));
        verify(notifications).notify(eq(1L), eq("REPORT_DONE"), contains("基线"), anyString());
    }

    @Test
    void releasesReservationWhenBothAiAndBaselineFail() {
        stubReadyJob();
        when(assessor.assess("{}", "JD", 1L)).thenThrow(IllegalStateException.class);
        when(baseline.baseline("{}", "JD")).thenThrow(IllegalStateException.class);
        when(jobs.failRunning(eq(4L), anyString())).thenReturn(true);

        worker.run(4L);
        verify(jobs).failRunning(eq(4L), anyString());
        verify(jobs, never()).succeed(anyLong(), anyInt(), anyString(), anyBoolean());
        verify(notifications).notify(eq(1L), eq("REPORT_FAILED"), anyString(), anyString());
    }

    private ReportCreateDto createDto() {
        var dto = new ReportCreateDto();
        dto.setResumeId(2L);
        dto.setTargetId(3L);
        return dto;
    }

    private void stubReadyJob() {
        var report = new AssessmentReport();
        report.setId(4L);
        report.setUserId(1L);
        report.setResumeId(2L);
        report.setTargetId(3L);
        when(jobs.claim(4L)).thenReturn(report);
        var resume = new Resume();
        resume.setParseStatus("DONE");
        resume.setParsedJson("{}");
        when(resumes.selectById(2L)).thenReturn(resume);
        var target = new JobTarget();
        target.setJdText("JD");
        when(targets.selectById(3L)).thenReturn(target);
    }

    private ReportSchema schema(int score) {
        var schema = new ReportSchema();
        schema.setScore(score);
        return schema;
    }
}
