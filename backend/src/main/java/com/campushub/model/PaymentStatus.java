package com.campushub.model;

public enum PaymentStatus {
    PENDING,
    SUCCESSFUL,
    FAILED,
    REFUNDED;

    public static PaymentStatus fromDb(String value) {
        return value == null ? null : valueOf(value.trim().toUpperCase());
    }
}
