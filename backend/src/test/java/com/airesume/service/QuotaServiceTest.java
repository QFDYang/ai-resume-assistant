package com.airesume.service;

import com.airesume.mapper.AssessmentQuotaMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class QuotaServiceTest {
    @Test
    @SuppressWarnings("unchecked")
    void reservationsReduceAvailableQuotaWithoutCountingAsUsed() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        var assessments = mock(AssessmentQuotaMapper.class);
        when(assessments.getUsage(eq(7L), any(LocalDate.class)))
                .thenReturn(new AssessmentQuotaMapper.Usage(2, 4));

        var quota = new QuotaService(redis, assessments).getQuotaStatus(7L);

        assertEquals(5, quota.getLimits().get("ASSESS"));
        assertEquals(2, quota.getUsed().get("ASSESS"));
        assertEquals(1, quota.getRemaining().get("ASSESS"));
        assertEquals(3, quota.getRemaining().get("PARSE"));
        verify(values, never()).get(startsWith("quota:7:ASSESS:"));
    }
}
