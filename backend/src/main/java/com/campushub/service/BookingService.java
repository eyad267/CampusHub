package com.campushub.service;

import com.campushub.dto.BookingForm;
import com.campushub.exception.BookingAccessDeniedException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.model.Booking;
import com.campushub.model.BookingStatus;
import com.campushub.model.Event;
import com.campushub.model.User;
import com.campushub.repository.BookingRepository;
import com.campushub.repository.EventRepository;
import com.campushub.validator.BookingValidator;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final BookingValidator bookingValidator;
    private final ProcedureService procedures;

    public BookingService(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            BookingValidator bookingValidator,
            ProcedureService procedures) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.bookingValidator = bookingValidator;
        this.procedures = procedures;
    }

    public Booking createBooking(Long eventId, BookingForm form, User owner) {
        if (owner == null || owner.getId() == null) {
            throw new BookingAccessDeniedException("You must be logged in to book tickets.");
        }
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));
        bookingValidator.validateBookingRequest(form, event);

        ProcedureService.BookingResult result =
                procedures.createBooking(owner.getId(), eventId, form.getTicketQuantity());
        return loadBookingByReference(result.reference());
    }

    @Transactional(readOnly = true)
    public Booking getBookingForOwner(String reference, User currentUser) {
        Booking booking = loadBookingByReference(reference);
        verifyOwnership(booking, currentUser);
        return booking;
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingsForUser(User currentUser) {
        if (currentUser == null || currentUser.getId() == null) {
            throw new BookingAccessDeniedException("You must be logged in to view your bookings.");
        }
        return bookingRepository.findByUserIdWithEvent(currentUser.getId());
    }

    public Booking cancelBookingForOwner(String reference, User currentUser) {
        Booking booking = loadBookingByReference(reference);
        verifyOwnership(booking, currentUser);
        bookingValidator.validateCancellation(booking);
        procedures.cancelBooking(booking.getId(), currentUser.getId(), "Cancelled by the student");
        return loadBookingByReference(reference);
    }

    @Transactional(readOnly = true)
    public List<Booking> searchForAdmin(String status, Long eventId, String query) {
        List<String> statuses = new ArrayList<>();
        BookingStatus parsed = parseStatus(status);
        if (parsed == null) {
            for (BookingStatus s : BookingStatus.values()) {
                statuses.add(s.dbValue());
            }
        } else {
            statuses.add(parsed.dbValue());
        }
        String cleanQuery = query == null ? "" : query.trim();
        return bookingRepository.searchForAdmin(statuses, eventId, cleanQuery);
    }

    private BookingStatus parseStatus(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return null;
        }
        try {
            return BookingStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    @Transactional(readOnly = true)
    public Booking loadBookingByReference(String reference) {
        String cleanRef = reference == null ? "" : reference.trim();
        if (cleanRef.isEmpty()) {
            throw new ResourceNotFoundException("Booking reference is required.");
        }
        Optional<Booking> booking = bookingRepository.findByBookingReferenceWithEventAndUser(cleanRef);
        if (booking.isEmpty()) {
            throw new ResourceNotFoundException("No booking found with reference: " + cleanRef);
        }
        return booking.get();
    }

    private void verifyOwnership(Booking booking, User currentUser) {
        if (currentUser == null
                || currentUser.getId() == null
                || booking.getStudent() == null
                || !booking.getStudent().getId().equals(currentUser.getId())) {
            throw new BookingAccessDeniedException("You do not have permission to access this booking.");
        }
    }
}
