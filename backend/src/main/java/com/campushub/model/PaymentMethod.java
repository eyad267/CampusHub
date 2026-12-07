package com.campushub.model;

public enum PaymentMethod {
    CARD,
    WALLET,
    BANK_TRANSFER,
    CASH;

    public static PaymentMethod fromDb(String value) {
        return value == null ? null : valueOf(value.trim().toUpperCase());
    }
}
