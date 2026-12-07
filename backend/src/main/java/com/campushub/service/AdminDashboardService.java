package com.campushub.service;

import com.campushub.dto.AdminDashboard;
import com.campushub.dto.TopEventRow;
import com.campushub.dto.UserSummaryRow;
import com.campushub.model.Booking;
import com.campushub.model.Event;
import com.campushub.model.Payment;
import com.campushub.repository.BookingRepository;
import com.campushub.repository.EventRepository;
import com.campushub.repository.PaymentRepository;
import com.campushub.repository.UserRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminDashboardService {

    private static final int LOW_STOCK_THRESHOLD = 10;

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    public AdminDashboardService(
            EventRepository eventRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            PaymentRepository paymentRepository,
            PaymentService paymentService) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.paymentService = paymentService;
    }

    public AdminDashboard build() {
        LocalDateTime now = LocalDateTime.now();

        List<Booking> recent = bookingRepository.findAllWithDetails(PageRequest.of(0, 8));
        Map<Long, Payment> payments = paymentService.paymentsByBookingId();

        long ticketsSold = toLong(bookingRepository.sumTicketsByStatus("confirmed"));

        return new AdminDashboard(
                eventRepository.count(),
                eventRepository.countUpcoming(now.toLocalDate(), now.toLocalTime()),
                userRepository.count(),
                userRepository.countByRole("student"),
                bookingRepository.count(),
                bookingRepository.countByBookingStatus("confirmed"),
                bookingRepository.countByBookingStatus("cancelled"),
                bookingRepository.countCreatedSince(now.minusDays(7)),
                ticketsSold,
                eventRepository.sumAvailableTickets(),
                paymentService.collectedRevenue(),
                paymentService.refundedAmount(),
                paymentService.countPaid(),
                paymentService.countRefunded(),
                recent,
                payments,
                topEvents(),
                eventRepository.findLowStock(now.toLocalDate(), now.toLocalTime(), LOW_STOCK_THRESHOLD),
                eventRepository.findUpcoming(now.toLocalDate(), now.toLocalTime(), PageRequest.of(0, 5)));
    }

    public List<TopEventRow> topEvents() {
        List<Object[]> rows = bookingRepository.revenueByEvent(PageRequest.of(0, 5));
        if (rows.isEmpty()) {
            return List.of();
        }

        Map<Long, Event> eventsById = new HashMap<>();
        for (Event event : eventRepository.findAll()) {
            eventsById.put(event.getId(), event);
        }

        List<TopEventRow> result = new ArrayList<>();
        for (Object[] row : rows) {
            Long eventId = row[0] == null ? null : ((Number) row[0]).longValue();
            Event event = eventId == null ? null : eventsById.get(eventId);
            result.add(new TopEventRow(
                    eventId,
                    row[1] == null ? "" : row[1].toString(),
                    event == null ? "" : event.getCategory(),
                    toLong(row[2]),
                    toBigDecimal(row[3]),
                    event == null ? 0 : event.getTotalCapacity()));
        }
        return result;
    }

    public List<UserSummaryRow> accounts(String query) {
        String clean = query == null ? "" : query.trim().toLowerCase();
        List<Object[]> rows = userRepository.bookingSummaryPerUser();

        List<UserSummaryRow> result = new ArrayList<>();
        for (Object[] row : rows) {
            String fullName = row[1] == null ? "" : row[1].toString();
            String email = row[2] == null ? "" : row[2].toString();
            String studentId = row[3] == null ? "" : row[3].toString();
            String role = row[4] == null ? "STUDENT" : row[4].toString().toUpperCase();

            if (!clean.isEmpty()
                    && !fullName.toLowerCase().contains(clean)
                    && !email.toLowerCase().contains(clean)
                    && !studentId.toLowerCase().contains(clean)) {
                continue;
            }

            result.add(new UserSummaryRow(
                    row[0] == null ? null : ((Number) row[0]).longValue(),
                    fullName,
                    email,
                    studentId,
                    role,
                    toLocalDateTime(row[5]),
                    toLong(row[6]),
                    toLong(row[7]),
                    toBigDecimal(row[8])));
        }
        return result;
    }

    public Map<Long, EventStat> eventStats() {
        Map<Long, EventStat> stats = new HashMap<>();
        for (Object[] row : bookingRepository.bookingFacts()) {
            if (row[0] == null) {
                continue;
            }
            Long eventId = ((Number) row[0]).longValue();
            String status = row[1] == null ? "" : row[1].toString();
            long quantity = toLong(row[2]);
            BigDecimal amount = toBigDecimal(row[3]);

            EventStat current = stats.getOrDefault(eventId, new EventStat(0, 0, BigDecimal.ZERO));
            long bookings = current.bookings() + 1;
            long tickets = "CONFIRMED".equalsIgnoreCase(status) ? current.ticketsSold() + quantity : current.ticketsSold();
            BigDecimal revenue = "CONFIRMED".equalsIgnoreCase(status)
                    ? current.revenue().add(amount)
                    : current.revenue();
            stats.put(eventId, new EventStat(bookings, tickets, revenue));
        }
        return stats;
    }

    public long countPayments() {
        return paymentRepository.count();
    }

    public record EventStat(long bookings, long ticketsSold, BigDecimal revenue) {
    }

    static long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(value.toString());
    }

    static LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        return null;
    }
}
