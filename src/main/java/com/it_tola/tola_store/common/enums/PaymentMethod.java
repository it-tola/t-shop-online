package com.it_tola.tola_store.common.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum PaymentMethod {
    BAKONG("Bakong KHQR"),
    ABA("ABA PayWay");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static PaymentMethod fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String clean = value.trim().toUpperCase();
        if (clean.contains("ABA") || clean.contains("PAYWAY")) {
            return ABA;
        }
        if (clean.contains("BAKONG") || clean.contains("KHQR")) {
            return BAKONG;
        }
        for (PaymentMethod method : values()) {
            if (method.name().equalsIgnoreCase(clean)) {
                return method;
            }
        }
        return null;
    }
}
