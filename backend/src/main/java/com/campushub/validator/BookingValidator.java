package com.campushub.validator;

import com.campushub.dto.BookingForm;
import com.campushub.exception.ValidationException;
import com.campushub.model.Booking;
import com.campushub.model.Event;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class BookingValidator {

    public static final int MAX_TICKETS_PER_BOOKING = 10;

    public int getMaxTicketsPerBooking() {
        return MAX_TICKETS_PER_BOOKING;
    }

    public void validateBookingRequest(BookingForm form, Event event) {
        if (form == null) {
            throw new ValidationException("Booking form submission is missing.");
        }
        if (event == null) {
            throw new IllegalArgumentException("Event must not be null.");
        }

        Map<String, String> fieldErrors = new LinkedHashMap<>();
        Integer qty = form.getTicketQuantity();
        if (qty == null || qty < 1 || qty > MAX_TICKETS_PER_BOOKING) {
            fieldErrors.put(
                    "ticketQuantity",
                    "Select between 1 and " + MAX_TICKETS_PER_BOOKING + " tickets per booking.");
        }
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted fields below.", fieldErrors);
        }

        if (!event.isPublished()) {
            throw new ValidationException("This event is not open for booking.");
        }
        if (!event.isUpcoming()) {
            throw new ValidationException("Booking is closed: the event has started or its registration deadline has passed.");
        }
        if (event.getAvailableTickets() <= 0) {
            throw new ValidationException("Sorry, this event is sold out.");
        }
        if (qty > event.getAvailableTickets()) {
            Map<String, String> quantityError = new LinkedHashMap<>();
            quantityError.put(
                    "ticketQuantity",
                    "Only " + event.getAvailableTickets() + " ticket(s) remaining for this event.");
            throw new ValidationException(
                    "Not enough tickets remaining to complete your request.",
                    quantityError);
        }
    }

    public void validateCancellation(Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("Booking must not be null.");
        }
        if (booking.isCancelled() || booking.isExpired()) {
            throw new ValidationException("This booking is already cancelled or expired.");
        }
    }
}
