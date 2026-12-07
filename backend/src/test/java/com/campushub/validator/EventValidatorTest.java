package com.campushub.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campushub.dto.EventForm;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EventValidatorTest {

    private final EventValidator validator = new EventValidator();

    private static EventForm validFutureForm() {
        EventForm form = new EventForm();
        form.setTitle("Robotics Expo");
        form.setCategory("Technology");
        form.setDescription("Annual campus robotics showcase and live hardware demos.");
        form.setVenue("Innovation Hub - Library Building");
        form.setEventDate(LocalDate.now().plusDays(7).toString());
        form.setEventTime("12:00");
        form.setEndTime("15:00");
        form.setTicketPrice("100.00");
        form.setTotalTickets("80");
        form.setEventStatus("published");
        return form;
    }

    @Test
    void validFutureEventHasNoErrors() {
        Map<String, String> errors = validator.validate(validFutureForm(), true, 0);
        assertTrue(errors.isEmpty(), () -> "Unexpected errors: " + errors);
    }

    @Test
    void rejectsEndTimeBeforeStartTime() {
        EventForm form = validFutureForm();
        form.setEndTime("11:00");
        Map<String, String> errors = validator.validate(form, true, 0);
        assertTrue(errors.containsKey("endTime"));
    }

    @Test
    void rejectsTotalTicketsBelowSoldCount() {
        EventForm form = validFutureForm();
        form.setTotalTickets("15");
        Map<String, String> errors = validator.validate(form, false, 20);
        assertTrue(errors.containsKey("totalTickets"));
    }

    @Test
    void rejectsNewEventScheduledInThePast() {
        EventForm form = validFutureForm();
        form.setEventDate(LocalDate.now().minusDays(2).toString());
        Map<String, String> errors = validator.validate(form, true, 0);
        assertFalse(errors.isEmpty());
        assertTrue(errors.containsKey("eventDate"));
    }
}
