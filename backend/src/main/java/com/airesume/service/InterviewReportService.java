package com.airesume.service;

import com.airesume.domain.dto.InterviewReportSchema;
import com.airesume.domain.entity.InterviewMessage;
import com.airesume.domain.entity.InterviewReport;
import com.airesume.domain.entity.InterviewSession;
import com.airesume.mapper.InterviewMessageMapper;
import com.airesume.mapper.InterviewReportMapper;
import com.airesume.service.ai.Interviewer;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewReportService {
    private final InterviewMessageMapper messageMapper;
    private final InterviewReportMapper interviewReportMapper;
    private final Interviewer interviewer;
    private final ObjectMapper objectMapper;

    @Transactional
    public void generateFinalReport(InterviewSession session) {
        List<InterviewMessage> allMessages = messageMapper.selectList(
                new LambdaQueryWrapper<InterviewMessage>()
                        .eq(InterviewMessage::getSessionId, session.getId())
                        .orderByAsc(InterviewMessage::getId));

        try {
            String roundsJson = objectMapper.writeValueAsString(allMessages);

            InterviewReport report = new InterviewReport();
            report.setSessionId(session.getId());
            report.setUserId(session.getUserId());
            report.setRoundsJson(roundsJson);

            try {
                InterviewReportSchema reportSchema = interviewer.generateReport(roundsJson, session.getUserId());
                report.setTotalScore(reportSchema.getTotalScore());
                report.setAdvice(reportSchema.getAdvice());
            } catch (Exception aiEx) {
                log.warn("AI生成面试报告失败, 降级为默认报告, sessionId={}", session.getId(), aiEx);
                report.setTotalScore(0);
                report.setAdvice("面试已完成，AI报告生成失败，请查看详细问答记录进行人工评估");
            }

            interviewReportMapper.insert(report);
        } catch (Exception e) {
            log.error("生成面试最终报告失败, sessionId={}", session.getId(), e);
        }
    }
}