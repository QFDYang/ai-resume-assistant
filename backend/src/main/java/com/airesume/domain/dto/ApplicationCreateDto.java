package com.airesume.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplicationCreateDto {
    @NotNull(message = "目标职位不能为空")
    private Long targetId;
}
