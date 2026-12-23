package com.airesume.async;

import com.airesume.domain.entity.InterviewSession;
import com.airesume.mapper.InterviewSessionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InterviewSessionCleanupTask {
    private final InterviewSessionMapper sessionMapper;

    @Scheduled(fixedRate = 600000)
    public void cleanupExpiredSessions() {
        LocalDateTime now = LocalDateTime.now();
        List<InterviewSession> expiredSessions = sessionMapper.selectList(
                new LambdaQueryWrapper<InterviewSession>()
                        .lt(InterviewSession::getExpireAt, now)
                        .in(InterviewSession::getStatus, "ASKING", "ANSWERING", "PAUSED"));

        for (InterviewSession session : expiredSessions) {
            session.setStatus("EXPIRED");
            sessionMapper.updateById(session);
            log.info("面试会话已过期, sessionId={}, userId={}", session.getId(), session.getUserId());
        }
    }
}