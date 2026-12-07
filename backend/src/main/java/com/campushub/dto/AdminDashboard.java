package com.campushub.dto;

import com.campushub.model.Booking;
import com.campushub.model.Event;
import com.campushub.model.Payment;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record AdminDashboard(
        long totalEvents,
        long upcomingEvents,
        long totalAccounts,
        long studentAccounts,
        long totalBookings,
        long confirmedBookings,
        long cancelledBookings,
        long bookingsLast7Days,
        long ticketsSold,
        long ticketsAvailable,
        BigDecimal collected,
        BigDecimal refunded,
        long paidPayments,
        long refundedPayments,
        List<Booking> recentBookings,
        Map<Long, Payment> paymentsByBooking,
        List<TopEventRow> topEvents,
        List<Event> lowStockEvents,
        List<Event> nextEvents) {
}
