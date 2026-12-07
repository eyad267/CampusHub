package com.campushub.controller;

import com.campushub.dto.EventForm;
import com.campushub.exception.ValidationException;
import com.campushub.model.Booking;
import com.campushub.model.Event;
import com.campushub.service.AdminDashboardService;
import com.campushub.service.BookingService;
import com.campushub.service.EventService;
import com.campushub.model.User;
import com.campushub.service.PaymentService;
import com.campushub.service.ProcedureService;
import com.campushub.service.ReportService;
import java.util.List;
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
@RequestMapping("/admin")
public class AdminController {

    private final AdminDashboardService dashboardService;
    private final EventService eventService;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final ProcedureService procedures;
    private final ReportService reportService;
    private final com.campushub.service.UserService userService;

    public AdminController(
            AdminDashboardService dashboardService,
            EventService eventService,
            BookingService bookingService,
            PaymentService paymentService,
            ProcedureService procedures,
            ReportService reportService,
            com.campushub.service.UserService userService) {
        this.userService = userService;
        this.dashboardService = dashboardService;
        this.eventService = eventService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.procedures = procedures;
        this.reportService = reportService;
    }

    private User admin(Model model) {
        return model.getAttribute("currentUser") instanceof User u ? u : null;
    }

    @GetMapping({"", "/"})
    public String index() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("dashboard", dashboardService.build());
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("pageTitle", "Overview");
        model.addAttribute("pageSubtitle", "Live snapshot of events, sales and registrations");
        return "admin/dashboard";
    }

    @GetMapping("/events")
    public String events(@RequestParam(name = "q", defaultValue = "") String query, Model model) {
        model.addAttribute("events", eventService.searchForAdmin(query));
        model.addAttribute("stats", dashboardService.eventStats());
        model.addAttribute("query", query);
        model.addAttribute("activeNav", "events");
        model.addAttribute("pageTitle", "Events");
        model.addAttribute("pageSubtitle", "Create, edit and retire the events on sale");
        return "admin/events";
    }

    @GetMapping("/events/new")
    public String newEventForm(Model model) {
        model.addAttribute("eventForm", new EventForm());
        prepareEventForm(model, false, null);
        return "admin/event-form";
    }

    @PostMapping("/events")
    public String createEvent(
            @ModelAttribute("eventForm") EventForm eventForm,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Event created = eventService.createEvent(eventForm, admin(model));
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event \"" + created.getTitle() + "\" is now published.");
            return "redirect:/admin/events";
        } catch (ValidationException ex) {
            model.addAttribute("eventForm", eventForm);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("fieldErrors", ex.getFieldErrors());
            prepareEventForm(model, false, null);
            return "admin/event-form";
        }
    }

    @GetMapping("/events/{id}/edit")
    public String editEventForm(@PathVariable Long id, Model model) {
        Event event = eventService.getEventById(id);
        model.addAttribute("eventForm", EventForm.from(event));
        prepareEventForm(model, true, event);
        return "admin/event-form";
    }

    @PostMapping("/events/{id}")
    public String updateEvent(
            @PathVariable Long id,
            @ModelAttribute("eventForm") EventForm eventForm,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Event updated = eventService.updateEvent(id, eventForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event \"" + updated.getTitle() + "\" was updated.");
            return "redirect:/admin/events";
        } catch (ValidationException ex) {
            model.addAttribute("eventForm", eventForm);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("fieldErrors", ex.getFieldErrors());
            prepareEventForm(model, true, eventService.getEventById(id));
            return "admin/event-form";
        }
    }

    @PostMapping("/events/{id}/delete")
    public String deleteEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Event event = eventService.getEventById(id);
            eventService.deleteEvent(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event \"" + event.getTitle() + "\" was deleted.");
        } catch (ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/events";
    }

    @GetMapping("/bookings")
    public String bookings(
            @RequestParam(name = "q", defaultValue = "") String query,
            @RequestParam(name = "status", defaultValue = "ALL") String status,
            @RequestParam(name = "eventId", required = false) Long eventId,
            Model model) {
        List<Booking> bookings = bookingService.searchForAdmin(status, eventId, query);

        model.addAttribute("bookings", bookings);
        model.addAttribute("payments", paymentService.paymentsByBookingId());
        model.addAttribute("events", eventService.getAllEvents());
        model.addAttribute("query", query);
        model.addAttribute("selectedStatus", status == null ? "ALL" : status.toUpperCase());
        model.addAttribute("selectedEventId", eventId);
        model.addAttribute("activeNav", "bookings");
        model.addAttribute("pageTitle", "Bookings");
        model.addAttribute("pageSubtitle", "Who booked, when, for which event and how they paid");
        return "admin/bookings";
    }

    @GetMapping("/users")
    public String users(@RequestParam(name = "q", defaultValue = "") String query, Model model) {
        model.addAttribute("accounts", dashboardService.accounts(query));
        model.addAttribute("query", query);
        model.addAttribute("activeNav", "users");
        model.addAttribute("pageTitle", "Accounts");
        model.addAttribute("pageSubtitle", "Everyone who registered, with their booking totals");
        return "admin/users";
    }

    @PostMapping("/users")
    public String createUser(
            @RequestParam("fullName") String fullName,
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("confirmPassword") String confirmPassword,
            @RequestParam("role") String role,
            @RequestParam(name = "studentIdNumber", defaultValue = "") String studentIdNumber,
            @RequestParam(name = "phone", defaultValue = "") String phone,
            RedirectAttributes redirectAttributes) {
        try {
            User created = userService.createAccountByAdmin(
                    fullName, email, password, confirmPassword, role, studentIdNumber, phone);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created: " + created.getEmail() + " (" + created.getRole() + ").");
        } catch (ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            redirectAttributes.addFlashAttribute("createErrors", ex.getFieldErrors());
            java.util.Map<String, String> keep = new java.util.LinkedHashMap<>();
            keep.put("fullName", fullName);
            keep.put("email", email);
            keep.put("role", role);
            keep.put("studentIdNumber", studentIdNumber);
            keep.put("phone", phone);
            redirectAttributes.addFlashAttribute("createForm", keep);
        }
        return "redirect:/admin/users";
    }

    private void prepareEventForm(Model model, boolean editMode, Event event) {
        model.addAttribute("editMode", editMode);
        model.addAttribute("eventId", event == null ? null : event.getId());
        model.addAttribute("categories", eventService.getAllCategories());
        model.addAttribute("venues", eventService.getAllVenueNames());
        model.addAttribute("ticketsSold", event == null ? 0 : eventService.ticketsSold(event));
        model.addAttribute("activeNav", "events");
        model.addAttribute("pageTitle", editMode ? "Edit event" : "New event");
        model.addAttribute("pageSubtitle", editMode
                ? "Change the details; sold seats are kept"
                : "Publish a new event to the catalogue");
    }

    @PostMapping("/bookings/{reference}/confirm-cash")
    public String confirmCash(
            @PathVariable String reference,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Booking booking = bookingService.loadBookingByReference(reference);
            String message = procedures.confirmCashPayment(booking.getId(), admin(model).getId());
            redirectAttributes.addFlashAttribute("successMessage", message + " (" + reference + ").");
        } catch (ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/bookings";
    }

    @GetMapping("/payments")
    public String payments(Model model) {
        model.addAttribute("payments", paymentService.recentPayments(200));
        model.addAttribute("activeNav", "payments");
        model.addAttribute("pageTitle", "Payments");
        model.addAttribute("pageSubtitle", "Every payment attempt: successful, failed and refunded");
        return "admin/payments";
    }

    @GetMapping("/reports")
    public String reports(Model model) {
        model.addAttribute("kpis", reportService.kpis());
        model.addAttribute("revenueByEvent", reportService.revenueByEvent());
        model.addAttribute("revenueByCategory", reportService.revenueByCategory());
        model.addAttribute("revenueByMonth", reportService.revenueByMonth());
        model.addAttribute("activeNav", "reports");
        model.addAttribute("pageTitle", "Reports");
        model.addAttribute("pageSubtitle", "Revenue by event, category and month");
        return "admin/reports";
    }

    @GetMapping("/check-in")
    public String checkInPage(Model model) {
        model.addAttribute("activeNav", "checkin");
        model.addAttribute("pageTitle", "Ticket check-in");
        model.addAttribute("pageSubtitle", "Scan or type a ticket code at the door");
        return "admin/check-in";
    }

    @PostMapping("/check-in")
    public String checkIn(
            @RequestParam("ticketCode") String ticketCode,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            String result = procedures.checkInTicket(ticketCode.trim(), admin(model).getId());
            redirectAttributes.addFlashAttribute("successMessage", result);
        } catch (ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/check-in";
    }
}
