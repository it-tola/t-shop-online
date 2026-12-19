package com.it_tola.tola_store.common.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

@Getter
public enum PaymentMethod {
    BAKONG("Bakong KHQR"),
    ABA("ABA PayWay"),
    CASH("CASH");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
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

        if (clean.contains("CASH")){
            return CASH;
        }
        for (PaymentMethod method : values()) {
            if (method.name().equalsIgnoreCase(clean)) {
                return method;
            }
        }
        return null;
    }
}
