package com.campushub.dto;

import com.campushub.model.Event;
import java.time.format.DateTimeFormatter;

public class EventForm {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private String title = "";
    private String category = "";
    private String description = "";
    private String venue = "";
    private String eventDate = "";
    private String eventTime = "";
    private String ticketPrice = "0.00";
    private String totalTickets = "50";
    private String organizer = "";
    private String endTime = "";
    private String registrationDeadline = "";
    private String eventStatus = "published";
    private String eventImage = "";

    public EventForm() {
    }

    public static EventForm from(Event event) {
        EventForm form = new EventForm();
        if (event == null) {
            return form;
        }
        form.title = event.getTitle() == null ? "" : event.getTitle();
        form.category = event.getCategory() == null ? "" : event.getCategory();
        form.description = event.getDescription() == null ? "" : event.getDescription();
        form.venue = event.getVenue() == null ? "" : event.getVenue();
        if (event.getEventDateTime() != null) {
            form.eventDate = event.getEventDateTime().format(DATE_FORMAT);
            form.eventTime = event.getEventDateTime().format(TIME_FORMAT);
        }
        form.ticketPrice = event.getTicketPrice() == null
                ? "0.00"
                : event.getTicketPrice().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        form.totalTickets = String.valueOf(event.getTotalTickets());
        form.organizer = event.getOrganizer() == null ? "" : event.getOrganizer();
        form.endTime = event.getEndTime() == null ? "" : event.getEndTime().format(TIME_FORMAT);
        form.registrationDeadline = event.getRegistrationDeadline() == null ? ""
                : event.getRegistrationDeadline().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
        form.eventStatus = event.getEventStatus() == null ? "published" : event.getEventStatus();
        form.eventImage = event.getEventImage() == null ? "" : event.getEventImage();
        return form;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public String getEventDate() {
        return eventDate;
    }

    public void setEventDate(String eventDate) {
        this.eventDate = eventDate;
    }

    public String getEventTime() {
        return eventTime;
    }

    public void setEventTime(String eventTime) {
        this.eventTime = eventTime;
    }

    public String getTicketPrice() {
        return ticketPrice;
    }

    public void setTicketPrice(String ticketPrice) {
        this.ticketPrice = ticketPrice;
    }

    public String getTotalTickets() {
        return totalTickets;
    }

    public void setTotalTickets(String totalTickets) {
        this.totalTickets = totalTickets;
    }

    public String getOrganizer() {
        return organizer;
    }

    public void setOrganizer(String organizer) {
        this.organizer = organizer;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getRegistrationDeadline() {
        return registrationDeadline;
    }

    public void setRegistrationDeadline(String registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    public String getEventStatus() {
        return eventStatus;
    }

    public void setEventStatus(String eventStatus) {
        this.eventStatus = eventStatus;
    }

    public String getEventImage() {
        return eventImage;
    }

    public void setEventImage(String eventImage) {
        this.eventImage = eventImage;
    }
}
