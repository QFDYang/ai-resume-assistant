package com.airesume.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InterviewSessionVo {
    private Long id;
    private Integer currentRound;
    private Integer currentQuestionIdx;
    private String status;
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;
}