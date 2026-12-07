package com.campushub.service;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ReportService {

    private final JdbcTemplate jdbc;

    public ReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> kpis() {
        return jdbc.queryForMap("SELECT * FROM v_admin_kpis");
    }

    public List<Map<String, Object>> revenueByEvent() {
        return jdbc.queryForList("""
                SELECT e.event_id AS eventId, e.title AS title, e.event_status AS status,
                       COALESCE(SUM(CASE WHEN p.payment_status = 'successful' THEN p.amount END), 0) AS revenue,
                       COALESCE(SUM(CASE WHEN p.payment_status = 'refunded' THEN p.amount END), 0) AS refunded,
                       COALESCE(SUM(CASE WHEN b.booking_status = 'confirmed' THEN b.number_of_tickets END), 0) AS tickets
                FROM events e
                LEFT JOIN bookings b ON b.event_id = e.event_id
                LEFT JOIN payments p ON p.booking_id = b.booking_id
                GROUP BY e.event_id, e.title, e.event_status
                ORDER BY revenue DESC, tickets DESC
                """);
    }

    public List<Map<String, Object>> revenueByCategory() {
        return jdbc.queryForList("""
                SELECT c.category_name AS category,
                       COALESCE(SUM(CASE WHEN p.payment_status = 'successful' THEN p.amount END), 0) AS revenue,
                       COALESCE(SUM(CASE WHEN b.booking_status = 'confirmed' THEN b.number_of_tickets END), 0) AS tickets
                FROM categories c
                LEFT JOIN events e ON e.category_id = c.category_id
                LEFT JOIN bookings b ON b.event_id = e.event_id
                LEFT JOIN payments p ON p.booking_id = b.booking_id
                GROUP BY c.category_id, c.category_name
                ORDER BY revenue DESC
                """);
    }

    public List<Map<String, Object>> revenueByMonth() {
        return jdbc.queryForList("""
                SELECT DATE_FORMAT(payment_date, '%Y-%m') AS month,
                       SUM(amount) AS revenue, COUNT(*) AS payments
                FROM payments
                WHERE payment_status = 'successful' AND payment_date IS NOT NULL
                GROUP BY DATE_FORMAT(payment_date, '%Y-%m')
                ORDER BY month DESC
                """);
    }
}
