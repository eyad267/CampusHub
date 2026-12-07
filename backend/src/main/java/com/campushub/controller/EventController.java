package com.campushub.controller;

import com.campushub.dto.BookingForm;
import com.campushub.model.Event;
import com.campushub.service.EventService;
import com.campushub.validator.BookingValidator;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/events")
public class EventController {

    private final EventService eventService;
    private final BookingValidator bookingValidator;

    public EventController(EventService eventService, BookingValidator bookingValidator) {
        this.eventService = eventService;
        this.bookingValidator = bookingValidator;
    }

    @GetMapping
    public String listEvents(
            @RequestParam(name = "q", defaultValue = "") String query,
            @RequestParam(name = "category", defaultValue = "") String category,
            Model model) {
        model.addAttribute("events", eventService.searchEvents(query, category));
        model.addAttribute("categories", eventService.getAllCategories());
        model.addAttribute("query", query);
        model.addAttribute("selectedCategory", category);
        return "events/list";
    }

    @GetMapping("/{id}")
    public String eventDetail(@PathVariable Long id, Model model) {
        boolean admin = Boolean.TRUE.equals(model.getAttribute("isAdmin"));
        Event event = eventService.getVisibleEvent(id, admin);
        int maxPerBooking = bookingValidator.getMaxTicketsPerBooking();
        int maxBookable = Math.min(maxPerBooking, event.getAvailableTickets());

        model.addAttribute("event", event);
        if (!model.containsAttribute("bookingForm")) {
            model.addAttribute("bookingForm", new BookingForm());
        }
        model.addAttribute("maxPerBooking", maxPerBooking);
        model.addAttribute("maxBookable", maxBookable);
        return "events/detail";
    }
}
