package com.airesume.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UsageStatsDto {
    private String date;
    private Integer totalCalls;
    private Integer totalInputTokens;
    private Integer totalOutputTokens;
    private BigDecimal totalCost;
}


    /*totalCost 用 BigDecimal 而不是 double，避免浮点精度问题（金额计算的标准做法）。*/