package com.campushub.controller;

import com.campushub.dto.BookingForm;
import com.campushub.dto.PaymentForm;
import com.campushub.exception.ValidationException;
import com.campushub.model.Booking;
import com.campushub.model.Event;
import com.campushub.model.User;
import com.campushub.service.CheckoutService;
import com.campushub.service.EventService;
import com.campushub.service.UserService;
import com.campushub.validator.BookingValidator;
import java.math.BigDecimal;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/checkout")
public class CheckoutController {

    private final EventService eventService;
    private final CheckoutService checkoutService;
    private final UserService userService;
    private final BookingValidator bookingValidator;

    public CheckoutController(
            EventService eventService,
            CheckoutService checkoutService,
            UserService userService,
            BookingValidator bookingValidator) {
        this.eventService = eventService;
        this.checkoutService = checkoutService;
        this.userService = userService;
        this.bookingValidator = bookingValidator;
    }

    @GetMapping("/{eventId}")
    public String paymentPage(
            @PathVariable Long eventId,
            @RequestParam(name = "qty", defaultValue = "1") int qty,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Event event = eventService.getEventById(eventId);

        if (!event.isUpcoming()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Booking is closed because this event has already started.");
            return "redirect:/events/" + eventId;
        }
        if (event.isSoldOut()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sorry, this event is sold out.");
            return "redirect:/events/" + eventId;
        }

        int maxBookable = Math.min(bookingValidator.getMaxTicketsPerBooking(), event.getAvailableTickets());
        int quantity = Math.min(Math.max(qty, 1), maxBookable);

        PaymentForm paymentForm = new PaymentForm();
        User currentUser = principal == null ? null : userService.findByEmail(principal.getName()).orElse(null);
        if (currentUser != null) {
            paymentForm.setCardholderName(currentUser.getFullName());
        }

        addCheckoutModel(model, event, quantity, maxBookable);
        model.addAttribute("paymentForm", paymentForm);
        return "checkout/payment";
    }

    @PostMapping("/{eventId}")
    public String pay(
            @PathVariable Long eventId,
            @RequestParam(name = "ticketQuantity", defaultValue = "1") int quantity,
            @ModelAttribute("paymentForm") PaymentForm paymentForm,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        User student = userService.getRequiredUserByEmail(principal.getName());

        BookingForm bookingForm = new BookingForm();
        bookingForm.setTicketQuantity(quantity);

        try {
            Booking booking = checkoutService.checkout(eventId, bookingForm, paymentForm, student);
            redirectAttributes.addFlashAttribute("justBooked", true);
            if (booking.isPending()) {
                redirectAttributes.addFlashAttribute("awaitingCash", true);
            } else {
                redirectAttributes.addFlashAttribute("paymentSuccess", true);
            }
            return "redirect:/bookings/confirmation/" + booking.getBookingReference();
        } catch (ValidationException ex) {
            Event event = eventService.getEventById(eventId);
            int maxBookable = Math.min(bookingValidator.getMaxTicketsPerBooking(),
                    Math.max(event.getAvailableTickets(), 1));
            int safeQuantity = Math.min(Math.max(quantity, 1), maxBookable);

            addCheckoutModel(model, event, safeQuantity, maxBookable);
            model.addAttribute("paymentForm", paymentForm);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("fieldErrors", ex.getFieldErrors());
            return "checkout/payment";
        }
    }

    private void addCheckoutModel(Model model, Event event, int quantity, int maxBookable) {
        BigDecimal unitPrice = event.getTicketPrice() == null ? BigDecimal.ZERO : event.getTicketPrice();
        model.addAttribute("event", event);
        model.addAttribute("quantity", quantity);
        model.addAttribute("maxBookable", maxBookable);
        model.addAttribute("unitPrice", unitPrice);
        model.addAttribute("orderTotal", unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }
}
