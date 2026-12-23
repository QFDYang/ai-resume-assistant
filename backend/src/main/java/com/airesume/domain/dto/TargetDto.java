package com.airesume.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TargetDto {
    @NotBlank(message = "职位名称不能为空")
    @Size(max = 128, message = "职位名称最长128字符")
    private String title;

    @Size(max = 128, message = "公司名称最长128字符")
    private String company;

    @NotBlank(message = "JD内容不能为空")
    private String jdText;
}