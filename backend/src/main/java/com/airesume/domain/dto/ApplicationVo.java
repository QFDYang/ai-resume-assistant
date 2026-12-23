package com.airesume.domain.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ApplicationVo {
    private Long id;
    private Long targetId;
    private Long resumeId;
    private String title;
    private String company;
    private String stage;
    private LocalDate appliedAt;
    private LocalDate nextActionAt;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
