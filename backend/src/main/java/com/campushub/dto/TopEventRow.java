package com.campushub.dto;

import java.math.BigDecimal;

public record TopEventRow(
        Long eventId,
        String title,
        String category,
        long ticketsSold,
        BigDecimal revenue,
        int capacity) {

    public int percentSold() {
        if (capacity <= 0) {
            return 0;
        }
        long percent = Math.round(ticketsSold * 100.0 / capacity);
        return (int) Math.min(100, percent);
    }
}
