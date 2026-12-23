package com.airesume.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AnswerDto {
    @NotBlank(message = "回答不能为空")
    private String answer;
}