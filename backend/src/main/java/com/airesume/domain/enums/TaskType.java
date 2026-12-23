package com.airesume.domain.enums;

import lombok.Getter;

@Getter
public enum TaskType {
    PARSE("gpt-4o-mini", 0.15),
    ASSESS("gpt-4o", 2.50),
    INTERVIEW("gpt-4o", 2.50),
    INTERVIEW_REPORT("gpt-4o", 2.50),
    EMBED("text-embedding-3-small", 0.02);

    private final String model;
    private final double pricePerKTokens;

    TaskType(String model, double pricePerKTokens) {
        this.model = model;
        this.pricePerKTokens = pricePerKTokens;
    }
}
