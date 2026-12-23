package com.airesume.domain.enums;

import java.util.Arrays;

public enum ApplicationStage {
    SAVED,
    APPLIED,
    ASSESSMENT,
    INTERVIEW,
    OFFER,
    REJECTED,
    WITHDRAWN;

    public static boolean contains(String value) {
        return value != null && Arrays.stream(values()).anyMatch(stage -> stage.name().equals(value));
    }
}
