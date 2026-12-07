package com.campushub.validator;

import com.campushub.dto.EventForm;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class EventValidator {

    public static final int MAX_TICKETS = 10000;
    public static final BigDecimal MAX_PRICE = new BigDecimal("10000.00");

    public Map<String, String> validate(EventForm form, boolean creating, int ticketsAlreadySold) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (form == null) {
            errors.put("title", "The event form is empty.");
            return errors;
        }

        String title = trim(form.getTitle());
        if (title.length() < 3 || title.length() > 150) {
            errors.put("title", "Title must be between 3 and 150 characters.");
        }

        String category = trim(form.getCategory());
        if (category.isEmpty() || category.length() > 60) {
            errors.put("category", "Pick or type a category (up to 60 characters).");
        }

        String description = trim(form.getDescription());
        if (description.length() < 10 || description.length() > 2000) {
            errors.put("description", "Description must be between 10 and 2000 characters.");
        }

        String venue = trim(form.getVenue());
        if (venue.length() < 2 || venue.length() > 150) {
            errors.put("venue", "Venue must be between 2 and 150 characters.");
        }

        String status = trim(form.getEventStatus()).toLowerCase();
        if (!status.isEmpty() && !status.equals("draft") && !status.equals("published")) {
            errors.put("eventStatus", "Status must be draft or published (use the cancel and complete actions for the rest).");
        }
        LocalTime end = parseTime(form.getEndTime());
        LocalTime start = parseTime(form.getEventTime());
        if (!trim(form.getEndTime()).isEmpty() && end == null) {
            errors.put("endTime", "Enter the end time as HH:MM.");
        } else if (end != null && start != null && !end.isAfter(start)) {
            errors.put("endTime", "The end time must be after the start time.");
        }
        if (!trim(form.getRegistrationDeadline()).isEmpty()) {
            LocalDateTime deadline = parseDeadline(form);
            LocalDateTime startsAt = parseDateTime(form);
            if (deadline == null) {
                errors.put("registrationDeadline", "Enter the deadline as yyyy-MM-ddTHH:mm.");
            } else if (startsAt != null && !deadline.isBefore(startsAt)) {
                errors.put("registrationDeadline", "The registration deadline must be before the event starts.");
            }
        }

        LocalDateTime when = parseDateTime(form);
        if (when == null) {
            errors.put("eventDate", "Enter a valid date (YYYY-MM-DD) and time (HH:MM).");
        } else if (creating && !when.isAfter(LocalDateTime.now())) {
            errors.put("eventDate", "A new event must be scheduled in the future.");
        }

        BigDecimal price = parsePrice(form.getTicketPrice());
        if (price == null) {
            errors.put("ticketPrice", "Enter a price such as 10 or 12.50 (0 means free).");
        } else if (price.compareTo(MAX_PRICE) > 0) {
            errors.put("ticketPrice", "Ticket price cannot be more than " + MAX_PRICE.toPlainString() + ".");
        }

        Integer total = parseTotalTickets(form.getTotalTickets());
        if (total == null) {
            errors.put("totalTickets", "Enter the number of seats as a whole number.");
        } else if (total < 1 || total > MAX_TICKETS) {
            errors.put("totalTickets", "Seats must be between 1 and " + MAX_TICKETS + ".");
        } else if (total < ticketsAlreadySold) {
            errors.put("totalTickets",
                    "You cannot go below the " + ticketsAlreadySold + " tickets that are already sold.");
        }

        return errors;
    }

    public LocalTime parseTime(String value) {
        String t = trim(value);
        if (t.isEmpty()) {
            return null;
        }
        try {
            return LocalTime.parse(t.length() == 5 ? t : t.substring(0, Math.min(8, t.length())));
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public LocalDateTime parseDeadline(EventForm form) {
        String t = trim(form.getRegistrationDeadline()).replace(' ', 'T');
        if (t.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(t.length() == 16 ? t + ":00" : t);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public LocalDateTime parseDateTime(EventForm form) {
        String date = trim(form.getEventDate());
        String time = trim(form.getEventTime());
        if (date.isEmpty() || time.isEmpty()) {
            return null;
        }
        try {
            LocalDate day = LocalDate.parse(date);
            LocalTime moment = LocalTime.parse(time.length() == 5 ? time : time + ":00");
            return LocalDateTime.of(day, moment);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public BigDecimal parsePrice(String value) {
        String clean = trim(value).replace(",", "");
        if (clean.isEmpty()) {
            return null;
        }
        try {
            BigDecimal price = new BigDecimal(clean);
            if (price.signum() < 0) {
                return null;
            }
            return price.setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public Integer parseTotalTickets(String value) {
        String clean = trim(value);
        if (clean.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(clean);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
