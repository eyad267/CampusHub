package com.campushub.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UserSummaryRow(
        Long id,
        String fullName,
        String email,
        String studentIdNumber,
        String role,
        LocalDateTime createdAt,
        long totalBookings,
        long ticketsBooked,
        BigDecimal totalSpent) {

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }
}
