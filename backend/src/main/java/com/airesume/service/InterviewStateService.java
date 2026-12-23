package com.airesume.service;

import com.airesume.domain.entity.InterviewSession;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewStateService {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX = "iv:";
    private static final Duration TTL = Duration.ofHours(1);

    public void save(InterviewSession session) {
        try {
            String json = objectMapper.writeValueAsString(session);
            redisTemplate.opsForValue().set(KEY_PREFIX + session.getId(), json, TTL);
        } catch (Exception e) {
            log.warn("Redis缓存面试会话失败, sessionId={}", session.getId(), e);
        }
    }

    public InterviewSession load(Long sessionId) {
        try {
            String json = redisTemplate.opsForValue().get(KEY_PREFIX + sessionId);
            if (json == null) {
                return null;
            }
            return objectMapper.readValue(json, InterviewSession.class);
        } catch (Exception e) {
            log.warn("Redis读取面试会话失败, sessionId={}", sessionId, e);
            return null;
        }
    }

    public void delete(Long sessionId) {
        redisTemplate.delete(KEY_PREFIX + sessionId);
    }
}