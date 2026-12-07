package com.campushub.controller;

import com.campushub.exception.ValidationException;
import com.campushub.model.Booking;
import com.campushub.model.Payment;
import com.campushub.model.User;
import com.campushub.service.BookingService;
import com.campushub.service.PaymentService;
import com.campushub.service.TicketService;
import com.campushub.service.UserService;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BookingController {

    private final BookingService bookingService;
    private final UserService userService;
    private final PaymentService paymentService;
    private final TicketService ticketService;

    public BookingController(
            BookingService bookingService,
            UserService userService,
            PaymentService paymentService,
            TicketService ticketService) {
        this.bookingService = bookingService;
        this.userService = userService;
        this.paymentService = paymentService;
        this.ticketService = ticketService;
    }

    @GetMapping("/bookings/confirmation/{reference}")
    public String confirmation(@PathVariable String reference, Principal principal, Model model) {
        User currentUser = resolveCurrentUser(model, principal);
        Booking booking = bookingService.getBookingForOwner(reference, currentUser);
        model.addAttribute("booking", booking);
        model.addAttribute("event", booking.getEvent());
        model.addAttribute("payment", paymentService.findForBooking(booking.getId()).orElse(null));
        model.addAttribute("tickets", ticketService.ticketsForBooking(booking.getId()));
        return "bookings/confirmation";
    }

    @GetMapping("/bookings")
    public String myBookings(Principal principal, Model model) {
        User currentUser = resolveCurrentUser(model, principal);
        List<Booking> bookings = bookingService.getBookingsForUser(currentUser);
        Map<Long, Payment> payments = paymentService.paymentsByBookingId();
        model.addAttribute("bookings", bookings);
        model.addAttribute("payments", payments);
        return "bookings/list";
    }

    @PostMapping("/bookings/{reference}/cancel")
    public String cancelBooking(
            @PathVariable String reference,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        User currentUser = resolveCurrentUser(model, principal);
        try {
            Booking cancelled = bookingService.cancelBookingForOwner(reference, currentUser);
            redirectAttributes.addFlashAttribute(
                    "cancelSuccess",
                    "Booking " + cancelled.getBookingReference()
                            + " has been cancelled, the seats were released and any payment was refunded.");
        } catch (ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/bookings/confirmation/" + reference;
    }

    private User resolveCurrentUser(Model model, Principal principal) {
        Object attr = model.getAttribute("currentUser");
        if (attr instanceof User user) {
            return user;
        }
        return userService.getRequiredUserByEmail(principal.getName());
    }
}
