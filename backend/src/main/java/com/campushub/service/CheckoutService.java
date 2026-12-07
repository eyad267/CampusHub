package com.campushub.service;

import com.campushub.dto.BookingForm;
import com.campushub.dto.PaymentForm;
import com.campushub.exception.ValidationException;
import com.campushub.model.Booking;
import com.campushub.model.Event;
import com.campushub.model.User;
import com.campushub.validator.BookingValidator;
import com.campushub.validator.PaymentValidator;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class CheckoutService {

    public static final String DECLINED_TEST_CARD = "4000000000000002";

    private final BookingService bookingService;
    private final EventService eventService;
    private final BookingValidator bookingValidator;
    private final PaymentValidator paymentValidator;
    private final ProcedureService procedures;

    public CheckoutService(
            BookingService bookingService,
            EventService eventService,
            BookingValidator bookingValidator,
            PaymentValidator paymentValidator,
            ProcedureService procedures) {
        this.bookingService = bookingService;
        this.eventService = eventService;
        this.bookingValidator = bookingValidator;
        this.paymentValidator = paymentValidator;
        this.procedures = procedures;
    }

    public Booking checkout(Long eventId, BookingForm bookingForm, PaymentForm paymentForm, User student) {
        Event event = eventService.getEventById(eventId);
        bookingValidator.validateBookingRequest(bookingForm, event);

        boolean payCash = !event.isFree() && "cash".equalsIgnoreCase(paymentForm.getPaymentMethod());
        boolean needsCard = !event.isFree() && !payCash;
        String digits = "";
        if (needsCard) {
            Map<String, String> cardErrors = paymentValidator.validate(paymentForm);
            if (!cardErrors.isEmpty()) {
                throw new ValidationException("Please check your card details.", cardErrors);
            }
            digits = PaymentValidator.normalizeCardNumber(paymentForm.getCardNumber());
        }

        Booking booking = bookingService.createBooking(eventId, bookingForm, student);
        if (payCash) {
            try {
                procedures.requestCashPayment(booking.getId(), student.getId());
            } catch (RuntimeException ex) {
                try {
                    procedures.cancelBooking(booking.getId(), student.getId(), "Cash payment could not be requested");
                } catch (RuntimeException ignored) {
                }
                throw ex;
            }
            return bookingService.loadBookingByReference(booking.getBookingReference());
        }
        if (!needsCard) {
            return booking;
        }

        ProcedureService.PaymentResult result;
        try {
            result = procedures.processPayment(
                    booking.getId(),
                    "card",
                    digits.substring(digits.length() - 4),
                    PaymentValidator.detectBrand(digits),
                    !DECLINED_TEST_CARD.equals(digits));
        } catch (RuntimeException ex) {
            try {
                procedures.cancelBooking(booking.getId(), student.getId(), "Payment could not be processed");
            } catch (RuntimeException ignored) {
            }
            throw ex;
        }

        if (!result.successful()) {
            throw new ValidationException(
                    "Your card was declined. No money was taken and the seats were released.",
                    Map.of("cardNumber", "This card was declined. Try another card."));
        }
        return bookingService.loadBookingByReference(booking.getBookingReference());
    }
}
