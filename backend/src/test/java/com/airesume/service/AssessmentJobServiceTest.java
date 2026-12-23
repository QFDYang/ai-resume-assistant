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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssessmentJobServiceTest {
    private static final long UID = 11L;
    private static final long RESUME = 21L;
    private static final long TARGET = 31L;
    private static final long REPORT = 41L;

    @Mock UserMapper users;
    @Mock ResumeMapper resumes;
    @Mock JobTargetMapper targets;
    @Mock AssessmentReportMapper reports;
    @Mock AssessmentQuotaMapper quota;
    @InjectMocks AssessmentJobService jobs;

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "RUNNING"})
    void returnsInFlightReportWithoutReservingAgain(String status) {
        stubOwnedPair("DONE");
        when(reports.selectOne(any())).thenReturn(report(status));

        assertEquals(new AssessmentJobService.Submission(REPORT, status, false),
                jobs.submit(UID, RESUME, TARGET));
        verify(reports, never()).insert(any(AssessmentReport.class));
        verifyNoInteractions(quota);
    }

    @Test
    void rejectsUnparsedResumeWithoutReserving() {
        stubOwnedPair("PARSING");
        var error = assertThrows(BizException.class, () -> jobs.submit(UID, RESUME, TARGET));
        assertEquals(422, error.getCode());
        verifyNoInteractions(quota);
    }

    @Test
    void rejectsResumeOwnedBySomeoneElse() {
        when(users.lockForAssessment(UID)).thenReturn(UID);
        Resume resume = new Resume();
        resume.setUserId(99L);
        when(resumes.selectById(RESUME)).thenReturn(resume);

        assertEquals(404, assertThrows(BizException.class, () -> jobs.submit(UID, RESUME, TARGET)).getCode());
        verifyNoInteractions(targets, reports, quota);
    }

    @Test
    void rejectsWhenAllFiveSlotsAreUsedOrReserved() {
        stubOwnedPair("DONE");
        when(quota.getUsage(eq(UID), any())).thenReturn(new AssessmentQuotaMapper.Usage(1, 5));
        var error = assertThrows(BizException.class, () -> jobs.submit(UID, RESUME, TARGET));
        assertEquals(429, error.getCode());
        verify(reports, never()).insert(any(AssessmentReport.class));
        verify(quota, never()).reserve(anyLong(), anyLong(), any());
    }

    @Test
    void reservesExactlyOneSlotForNewReport() {
        stubOwnedPair("DONE");
        when(quota.getUsage(eq(UID), any())).thenReturn(new AssessmentQuotaMapper.Usage(3, 4));
        when(reports.insert(any(AssessmentReport.class))).thenAnswer(call -> {
            AssessmentReport inserted = call.getArgument(0);
            assertEquals("PENDING", inserted.getStatus());
            inserted.setId(REPORT);
            return 1;
        });

        assertEquals(new AssessmentJobService.Submission(REPORT, "PENDING", true),
                jobs.submit(UID, RESUME, TARGET));
        var order = inOrder(users, reports, quota);
        order.verify(users).lockForAssessment(UID);
        order.verify(reports).selectOne(any());
        order.verify(quota).getUsage(eq(UID), any());
        order.verify(reports).insert(any(AssessmentReport.class));
        order.verify(quota).reserve(eq(REPORT), eq(UID), any());
    }

    @Test
    void claimsOnlyOnceAndSettlesSuccessfulFallbackOnlyOnce() {
        AssessmentReport report = report("PENDING");
        when(reports.selectByIdForUpdate(REPORT)).thenReturn(report);

        assertEquals("RUNNING", jobs.claim(REPORT).getStatus());
        assertNull(jobs.claim(REPORT));
        assertTrue(jobs.succeed(REPORT, 65, "{}", true));
        assertEquals("DONE", report.getStatus());
        assertTrue(report.getIsFallback());
        assertFalse(jobs.succeed(REPORT, 65, "{}", true));
        assertFalse(jobs.failRunning(REPORT, "不会覆盖成功结果"));
        verify(quota).settle(REPORT, "USED");
        verifyNoMoreInteractions(quota);
    }

    @Test
    void dispatchRejectionReleasesReservation() {
        AssessmentReport report = report("PENDING");
        when(reports.selectByIdForUpdate(REPORT)).thenReturn(report);
        jobs.failDispatch(REPORT);
        assertEquals("FAILED", report.getStatus());
        assertNull(jobs.claim(REPORT));
        verify(quota).settle(REPORT, "RELEASED");
    }

    @Test
    void failedAssessmentReleasesReservationAndMayBeDeleted() {
        AssessmentReport report = report("RUNNING");
        when(reports.selectByIdForUpdate(REPORT)).thenReturn(report);
        assertThrows(BizException.class, () -> jobs.delete(REPORT, UID));
        assertTrue(jobs.failRunning(REPORT, "评估失败"));
        assertEquals("FAILED", report.getStatus());
        verify(quota).settle(REPORT, "RELEASED");
        jobs.delete(REPORT, UID);
        verify(reports).deleteById(REPORT);
        verifyNoMoreInteractions(quota);
    }

    private void stubOwnedPair(String status) {
        when(users.lockForAssessment(UID)).thenReturn(UID);
        Resume resume = new Resume();
        resume.setId(RESUME);
        resume.setUserId(UID);
        resume.setParseStatus(status);
        resume.setParsedJson("{}");
        when(resumes.selectById(RESUME)).thenReturn(resume);
        JobTarget target = new JobTarget();
        target.setUserId(UID);
        target.setResumeId(RESUME);
        when(targets.selectById(TARGET)).thenReturn(target);
    }

    private AssessmentReport report(String status) {
        AssessmentReport report = new AssessmentReport();
        report.setId(REPORT);
        report.setUserId(UID);
        report.setStatus(status);
        return report;
    }
}
