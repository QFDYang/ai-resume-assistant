package com.airesume.service;

import com.airesume.common.BizException;
import com.airesume.domain.dto.QuotaVo;
import com.airesume.mapper.AssessmentQuotaMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuotaService {

    private final StringRedisTemplate redisTemplate;
    private final AssessmentQuotaMapper assessmentQuotaMapper;

    private static final String QUOTA_PREFIX = "quota:";
    static final String ASSESS = "ASSESS";
    static final int ASSESS_DAILY_LIMIT = 5;
    private static final Map<String, Integer> DEFAULT_LIMITS = Map.of(
            "PARSE", 3,
            ASSESS, ASSESS_DAILY_LIMIT,
            "INTERVIEW", 2,
            "EMBED", 5
    );

    public void checkQuota(Long userId, String taskType) {
        int limit = DEFAULT_LIMITS.getOrDefault(taskType, 999);
        String key = quotaKey(userId, taskType);
        String usedStr = redisTemplate.opsForValue().get(key);
        int used = usedStr != null ? Integer.parseInt(usedStr) : 0;

        if (used >= limit) {
            throw new BizException(429, "今日" + taskType + "配额已用尽（上限" + limit + "次）");
        }
    }

    public void incrementUsage(Long userId, String taskType) {
        String key = quotaKey(userId, taskType);
        Long newVal = redisTemplate.opsForValue().increment(key);
        if (newVal != null && newVal == 1) {
            redisTemplate.expire(key, java.time.Duration.ofSeconds(secondsUntilMidnight()));
        }
    }

    public QuotaVo getQuotaStatus(Long userId) {
        QuotaVo vo = new QuotaVo();
        Map<String, Integer> usedMap = new HashMap<>();
        Map<String, Integer> remainingMap = new HashMap<>();

        for (Map.Entry<String, Integer> entry : DEFAULT_LIMITS.entrySet()) {
            String taskType = entry.getKey();
            int limit = entry.getValue();
            if (ASSESS.equals(taskType)) {
                var usage = assessmentQuotaMapper.getUsage(userId, LocalDate.now());
                usedMap.put(taskType, usage.used());
                remainingMap.put(taskType, Math.max(0, limit - usage.occupied()));
                continue;
            }
            String key = quotaKey(userId, taskType);
            String usedStr = redisTemplate.opsForValue().get(key);
            int used = usedStr != null ? Integer.parseInt(usedStr) : 0;

            usedMap.put(taskType, used);
            remainingMap.put(taskType, Math.max(0, limit - used));
        }

        vo.setLimits(DEFAULT_LIMITS);
        vo.setUsed(usedMap);
        vo.setRemaining(remainingMap);
        return vo;
    }

    private String quotaKey(Long userId, String taskType) {
        return QUOTA_PREFIX + userId + ":" + taskType + ":" + LocalDate.now();
    }

    private long secondsUntilMidnight() {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return java.time.Duration.between(now, midnight).getSeconds();
    }
}