package com.airesume.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AssessmentReportVo {
    private Long id;
    private Long resumeId;
    private Long targetId;
    private Integer score;
    private String matchJson;
    private String status;
    private Boolean isFallback;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}