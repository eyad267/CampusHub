package com.campushub.model;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    EXPIRED;

    public String dbValue() {
        return name().toLowerCase();
    }

    public static BookingStatus fromDb(String value) {
        return value == null ? null : valueOf(value.trim().toUpperCase());
    }
}
