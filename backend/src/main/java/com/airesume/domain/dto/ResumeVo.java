package com.airesume.domain.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ResumeVo {
    private Long id;
    private String filename;
    private String mimeType;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String rawText;

    private String parsedJson;
    private String parseStatus;
    private String parseError;
    private Boolean isDefault;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}