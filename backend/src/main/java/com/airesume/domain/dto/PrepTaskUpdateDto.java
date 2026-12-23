package com.airesume.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PrepTaskUpdateDto {
    @NotBlank(message = "任务标题不能为空")
    @Size(max = 200, message = "任务标题最长200字符")
    private String title;
    @Size(max = 2000, message = "任务说明最长2000字符")
    private String description;
    @NotBlank(message = "任务状态不能为空")
    private String status;
    private LocalDate dueDate;
}
