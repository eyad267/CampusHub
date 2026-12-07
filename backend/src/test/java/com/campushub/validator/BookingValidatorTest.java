package com.campushub.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campushub.dto.BookingForm;
import com.campushub.exception.ValidationException;
import com.campushub.model.Event;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class BookingValidatorTest {

    private final BookingValidator validator = new BookingValidator();

    private static Event upcomingPublishedEvent(int availableSeats) throws Exception {
        Event event = new Event();
        event.setTitle("AI Bootcamp");
        event.setEventStatus("published");
        event.setEventDate(LocalDate.now().plusDays(5));
        event.setStartTime(LocalTime.of(14, 0));
        event.setEndTime(LocalTime.of(17, 0));
        event.setRegistrationDeadline(LocalDateTime.now().plusDays(4));
        event.setTotalCapacity(100);
        Field field = Event.class.getDeclaredField("availableCapacity");
        field.setAccessible(true);
        field.setInt(event, availableSeats);
        return event;
    }

    @Test
    void acceptsValidBookingQuantity() throws Exception {
        BookingForm form = new BookingForm();
        form.setTicketQuantity(2);
        assertDoesNotThrow(() -> validator.validateBookingRequest(form, upcomingPublishedEvent(10)));
    }

    @Test
    void rejectsOutOfBoundsQuantity() throws Exception {
        BookingForm form = new BookingForm();
        form.setTicketQuantity(11);
        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> validator.validateBookingRequest(form, upcomingPublishedEvent(50)));
        assertTrue(ex.getFieldErrors().containsKey("ticketQuantity"));
    }

    @Test
    void rejectsSoldOutEvent() throws Exception {
        BookingForm form = new BookingForm();
        form.setTicketQuantity(1);
        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> validator.validateBookingRequest(form, upcomingPublishedEvent(0)));
        assertEquals("Sorry, this event is sold out.", ex.getMessage());
    }

    @Test
    void rejectsQuantityExceedingRemainingSeats() throws Exception {
        BookingForm form = new BookingForm();
        form.setTicketQuantity(5);
        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> validator.validateBookingRequest(form, upcomingPublishedEvent(3)));
        assertTrue(ex.getFieldErrors().get("ticketQuantity").contains("Only 3"));
    }

    @Test
    void rejectsDraftEvent() throws Exception {
        Event event = upcomingPublishedEvent(10);
        event.setEventStatus("draft");
        BookingForm form = new BookingForm();
        form.setTicketQuantity(1);
        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> validator.validateBookingRequest(form, event));
        assertEquals("This event is not open for booking.", ex.getMessage());
    }
}
