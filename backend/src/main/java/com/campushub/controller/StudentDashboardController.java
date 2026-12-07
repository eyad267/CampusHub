package com.campushub.controller;

import com.campushub.model.Booking;
import com.campushub.model.Event;
import com.campushub.model.Payment;
import com.campushub.model.User;
import com.campushub.service.BookingService;
import com.campushub.service.EventService;
import com.campushub.service.PaymentService;
import com.campushub.service.UserService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class StudentDashboardController {

    private final UserService userService;
    private final BookingService bookingService;
    private final EventService eventService;
    private final PaymentService paymentService;

    public StudentDashboardController(
            UserService userService,
            BookingService bookingService,
            EventService eventService,
            PaymentService paymentService) {
        this.userService = userService;
        this.bookingService = bookingService;
        this.eventService = eventService;
        this.paymentService = paymentService;
    }

    @GetMapping("/dashboard")
    public String dashboard(
            @RequestParam(name = "q", defaultValue = "") String query,
            @RequestParam(name = "category", defaultValue = "") String category,
            @RequestParam(name = "price", defaultValue = "all") String price,
            @RequestParam(name = "sort", defaultValue = "date") String sort,
            Principal principal,
            Model model) {

        User student = userService.getRequiredUserByEmail(principal.getName());
        List<Booking> bookings = bookingService.getBookingsForUser(student);
        Map<Long, Payment> payments = paymentService.paymentsByBookingId();

        LocalDateTime now = LocalDateTime.now();
        List<Booking> upcoming = bookings.stream()
                .filter(Booking::isConfirmed)
                .filter(booking -> booking.getEvent() != null
                        && booking.getEvent().getEventDateTime() != null
                        && booking.getEvent().getEventDateTime().isAfter(now))
                .sorted(Comparator.comparing(booking -> booking.getEvent().getEventDateTime()))
                .toList();

        long ticketsBooked = bookings.stream()
                .filter(Booking::isConfirmed)
                .mapToLong(Booking::getTicketQuantity)
                .sum();
        BigDecimal totalSpent = bookings.stream()
                .filter(Booking::isConfirmed)
                .map(Booking::getTotalAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long cancelled = bookings.stream().filter(Booking::isCancelled).count();

        List<Event> events = eventService.searchCatalogue(query, category, price, sort);

        model.addAttribute("student", student);
        model.addAttribute("firstName", firstNameOf(student.getFullName()));
        model.addAttribute("bookings", bookings);
        model.addAttribute("upcomingBookings", upcoming);
        model.addAttribute("payments", payments);
        model.addAttribute("ticketsBooked", ticketsBooked);
        model.addAttribute("totalSpent", totalSpent);
        model.addAttribute("cancelledBookings", cancelled);
        model.addAttribute("events", events);
        model.addAttribute("categories", eventService.getAllCategories());
        model.addAttribute("query", query);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedPrice", price);
        model.addAttribute("selectedSort", sort);
        return "dashboard/student";
    }

    private String firstNameOf(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "there";
        }
        String trimmed = fullName.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }
}
