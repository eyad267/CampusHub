package com.campushub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "tickets")
public class Ticket {

    @Id
    @Column(name = "ticket_id")
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "ticket_code", nullable = false, length = 24)
    private String ticketCode;

    @Column(name = "qr_code", nullable = false, length = 255)
    private String qrCode;

    @Column(name = "ticket_status", nullable = false, length = 12)
    private String ticketStatus;

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;

    public boolean isValid() {
        return "valid".equalsIgnoreCase(ticketStatus);
    }

    public boolean isUsed() {
        return "used".equalsIgnoreCase(ticketStatus);
    }

    public boolean isCancelled() {
        return "cancelled".equalsIgnoreCase(ticketStatus);
    }

    public Long getId() {
        return id;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public Event getEvent() {
        return event;
    }

    public String getTicketCode() {
        return ticketCode;
    }

    public String getQrCode() {
        return qrCode;
    }

    public String getTicketStatus() {
        return ticketStatus == null ? null : ticketStatus.toUpperCase();
    }

    public LocalDateTime getCheckedInAt() {
        return checkedInAt;
    }
}
