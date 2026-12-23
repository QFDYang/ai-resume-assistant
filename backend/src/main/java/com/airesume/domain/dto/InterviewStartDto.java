package com.airesume.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InterviewStartDto {
    @NotNull(message = "目标职位ID不能为空")
    private Long targetId;
}