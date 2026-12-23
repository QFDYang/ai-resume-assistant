package com.airesume.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ApplicationUpdateDto {
    @NotBlank(message = "求职阶段不能为空")
    private String stage;
    private LocalDate appliedAt;
    private LocalDate nextActionAt;
    @Size(max = 2000, message = "备注最长2000字符")
    private String notes;
}
