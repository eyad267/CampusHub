package com.campushub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category categoryRef;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venueRef;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "admin_id", nullable = false, updatable = false)
    private User admin;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "registration_deadline", nullable = false)
    private LocalDateTime registrationDeadline;

    @Column(name = "total_capacity", nullable = false)
    private int totalCapacity;

    @Column(name = "available_capacity", nullable = false, insertable = false, updatable = false)
    private int availableCapacity;

    @Column(name = "ticket_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPrice = BigDecimal.ZERO;

    @Column(name = "event_image", length = 255)
    private String eventImage;

    @Column(name = "event_status", nullable = false, length = 12)
    private String eventStatus = "draft";

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public Event() {
    }

    public LocalDateTime getEventDateTime() {
        return eventDate == null || startTime == null ? null : LocalDateTime.of(eventDate, startTime);
    }

    public LocalDateTime getEventEndDateTime() {
        return eventDate == null || endTime == null ? null : LocalDateTime.of(eventDate, endTime);
    }

    public boolean isPublished() {
        return "published".equalsIgnoreCase(eventStatus);
    }

    public boolean isCancelled() {
        return "cancelled".equalsIgnoreCase(eventStatus);
    }

    public boolean isCompleted() {
        return "completed".equalsIgnoreCase(eventStatus);
    }

    public boolean isDraft() {
        return "draft".equalsIgnoreCase(eventStatus);
    }

    public boolean isUpcoming() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = getEventDateTime();
        return isPublished()
                && start != null && start.isAfter(now)
                && (registrationDeadline == null || !registrationDeadline.isBefore(now));
    }

    public boolean isSoldOut() {
        return availableCapacity <= 0;
    }

    public boolean isFree() {
        return ticketPrice == null || ticketPrice.compareTo(BigDecimal.ZERO) == 0;
    }

    public String getCategory() {
        return categoryRef == null ? null : categoryRef.getName();
    }

    public String getVenue() {
        return venueRef == null ? null : venueRef.getLabel();
    }

    public String getOrganizer() {
        return admin == null ? null : admin.getFullName();
    }

    public int getTotalTickets() {
        return totalCapacity;
    }

    public int getAvailableTickets() {
        return availableCapacity;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Category getCategoryRef() {
        return categoryRef;
    }

    public void setCategoryRef(Category categoryRef) {
        this.categoryRef = categoryRef;
    }

    public Venue getVenueRef() {
        return venueRef;
    }

    public void setVenueRef(Venue venueRef) {
        this.venueRef = venueRef;
    }

    public User getAdmin() {
        return admin;
    }

    public void setAdmin(User admin) {
        this.admin = admin;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public LocalDateTime getRegistrationDeadline() {
        return registrationDeadline;
    }

    public void setRegistrationDeadline(LocalDateTime registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    public int getTotalCapacity() {
        return totalCapacity;
    }

    public void setTotalCapacity(int totalCapacity) {
        this.totalCapacity = totalCapacity;
    }

    public int getAvailableCapacity() {
        return availableCapacity;
    }

    public BigDecimal getTicketPrice() {
        return ticketPrice;
    }

    public void setTicketPrice(BigDecimal ticketPrice) {
        this.ticketPrice = ticketPrice;
    }

    public String getEventImage() {
        return eventImage;
    }

    public void setEventImage(String eventImage) {
        this.eventImage = eventImage;
    }

    public String getEventStatus() {
        return eventStatus;
    }

    public void setEventStatus(String eventStatus) {
        this.eventStatus = eventStatus == null ? null : eventStatus.toLowerCase();
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
