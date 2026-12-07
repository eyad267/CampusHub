package com.campushub.service;

import com.campushub.exception.ValidationException;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Types;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ProcedureService {

    public record BookingResult(long bookingId, String reference, BigDecimal total) {
    }

    public record PaymentResult(long paymentId, String status, String transactionReference) {
        public boolean successful() {
            return "successful".equalsIgnoreCase(status);
        }
    }

    public record CancelResult(BigDecimal refunded, String message) {
    }

    private final JdbcTemplate jdbc;

    public ProcedureService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public BookingResult createBooking(long studentId, long eventId, int tickets) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_create_booking(?,?,?,?,?,?)}")) {
                cs.setLong(1, studentId);
                cs.setLong(2, eventId);
                cs.setInt(3, tickets);
                cs.registerOutParameter(4, Types.BIGINT);
                cs.registerOutParameter(5, Types.VARCHAR);
                cs.registerOutParameter(6, Types.DECIMAL);
                cs.execute();
                return new BookingResult(cs.getLong(4), cs.getString(5), cs.getBigDecimal(6));
            }
        }));
    }

    public PaymentResult processPayment(long bookingId, String method, String last4, String brand, boolean approve) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_process_payment(?,?,?,?,?,?,?,?)}")) {
                cs.setLong(1, bookingId);
                cs.setString(2, method);
                cs.setString(3, last4);
                cs.setString(4, brand);
                cs.setInt(5, approve ? 1 : 0);
                cs.registerOutParameter(6, Types.BIGINT);
                cs.registerOutParameter(7, Types.VARCHAR);
                cs.registerOutParameter(8, Types.VARCHAR);
                cs.execute();
                return new PaymentResult(cs.getLong(6), cs.getString(7), cs.getString(8));
            }
        }));
    }

    public String requestCashPayment(long bookingId, long studentId) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_request_cash_payment(?,?,?,?)}")) {
                cs.setLong(1, bookingId);
                cs.setLong(2, studentId);
                cs.registerOutParameter(3, Types.BIGINT);
                cs.registerOutParameter(4, Types.VARCHAR);
                cs.execute();
                return cs.getString(4);
            }
        }));
    }

    public String confirmCashPayment(long bookingId, long adminId) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_confirm_cash_payment(?,?,?)}")) {
                cs.setLong(1, bookingId);
                cs.setLong(2, adminId);
                cs.registerOutParameter(3, Types.VARCHAR);
                cs.execute();
                return cs.getString(3);
            }
        }));
    }

    public CancelResult cancelBooking(long bookingId, long actorId, String reason) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_cancel_booking(?,?,?,?,?)}")) {
                cs.setLong(1, bookingId);
                cs.setLong(2, actorId);
                cs.setString(3, reason);
                cs.registerOutParameter(4, Types.DECIMAL);
                cs.registerOutParameter(5, Types.VARCHAR);
                cs.execute();
                return new CancelResult(cs.getBigDecimal(4), cs.getString(5));
            }
        }));
    }

    public String checkInTicket(String ticketCode, long staffId) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_check_in_ticket(?,?,?)}")) {
                cs.setString(1, ticketCode);
                cs.setLong(2, staffId);
                cs.registerOutParameter(3, Types.VARCHAR);
                cs.execute();
                return cs.getString(3);
            }
        }));
    }

    public int expireStaleBookings(int minutes) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_expire_stale_bookings(?,?)}")) {
                cs.setInt(1, minutes);
                cs.registerOutParameter(2, Types.INTEGER);
                cs.execute();
                return cs.getInt(2);
            }
        }));
    }

    public int sendEventReminders(java.time.LocalDateTime now, int minutes) {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_send_event_reminders(?,?,?)}")) {
                cs.setString(1, now.withNano(0).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                cs.setInt(2, minutes);
                cs.registerOutParameter(3, Types.INTEGER);
                cs.execute();
                return cs.getInt(3);
            }
        }));
    }

    public int closeFinishedEvents() {
        return run(() -> jdbc.execute((java.sql.Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_close_finished_events(?)}")) {
                cs.registerOutParameter(1, Types.INTEGER);
                cs.execute();
                return cs.getInt(1);
            }
        }));
    }

    private <T> T run(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (DataAccessException ex) {
            Throwable root = ex.getMostSpecificCause();
            String message = root == null ? ex.getMessage() : root.getMessage();
            if (message == null || message.isBlank()) {
                message = "The database rejected the request.";
            }
            message = Character.toUpperCase(message.charAt(0)) + message.substring(1);
            throw new ValidationException(message);
        }
    }
}
