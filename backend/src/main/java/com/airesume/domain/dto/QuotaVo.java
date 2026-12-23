package com.airesume.domain.dto;

import lombok.Data;

import java.util.Map;

@Data
public class QuotaVo {
    private Map<String, Integer> limits;
    private Map<String, Integer> used;
    private Map<String, Integer> remaining;
}