package com.campushub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "bookings")
public class Booking {

    public static final int CANCEL_WINDOW_HOURS = 24;

    @Id
    @Column(name = "booking_id")
    private Long id;

    @Column(name = "booking_reference", nullable = false, length = 24)
    private String bookingReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "booking_date")
    private LocalDateTime bookingDate;

    @Column(name = "number_of_tickets", nullable = false)
    private int numberOfTickets;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "booking_status", nullable = false, length = 12)
    private String bookingStatus;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Booking() {
    }

    public BookingStatus getStatus() {
        return BookingStatus.fromDb(bookingStatus);
    }

    public boolean isPending() {
        return getStatus() == BookingStatus.PENDING;
    }

    public boolean isConfirmed() {
        return getStatus() == BookingStatus.CONFIRMED;
    }

    public boolean isCancelled() {
        return getStatus() == BookingStatus.CANCELLED;
    }

    public boolean isExpired() {
        return getStatus() == BookingStatus.EXPIRED;
    }

    public boolean isCancellable() {
        if (!(isPending() || isConfirmed()) || event == null || event.getEventDateTime() == null) {
            return false;
        }
        return Duration.between(LocalDateTime.now(), event.getEventDateTime()).toHours() >= CANCEL_WINDOW_HOURS;
    }

    public Long getId() {
        return id;
    }

    public String getBookingReference() {
        return bookingReference;
    }

    public Event getEvent() {
        return event;
    }

    public User getStudent() {
        return student;
    }

    public User getUser() {
        return student;
    }

    public String getStudentName() {
        return student == null ? null : student.getFullName();
    }

    public String getStudentEmail() {
        return student == null ? null : student.getEmail();
    }

    public String getStudentIdNumber() {
        return student == null ? null : student.getStudentIdNumber();
    }

    public int getNumberOfTickets() {
        return numberOfTickets;
    }

    public int getTicketQuantity() {
        return numberOfTickets;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public LocalDateTime getBookingDate() {
        return bookingDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt != null ? createdAt : bookingDate;
    }

    public LocalDateTime getCancelledAt() {
        return isCancelled() ? updatedAt : null;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
