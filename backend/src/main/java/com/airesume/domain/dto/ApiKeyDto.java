package com.airesume.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ApiKeyDto {
    @NotBlank(message = "API Key 不能为空")
    private String apiKey;

    private String baseUrl;
}