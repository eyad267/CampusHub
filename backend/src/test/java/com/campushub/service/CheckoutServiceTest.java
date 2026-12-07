package com.campushub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campushub.dto.BookingForm;
import com.campushub.dto.PaymentForm;
import com.campushub.exception.ValidationException;
import com.campushub.model.Booking;
import com.campushub.model.Event;
import com.campushub.model.User;
import com.campushub.validator.BookingValidator;
import com.campushub.validator.PaymentValidator;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CheckoutServiceTest {

    private BookingService bookingService;
    private EventService eventService;
    private ProcedureService procedures;
    private CheckoutService checkoutService;

    @BeforeEach
    void setUp() {
        bookingService = mock(BookingService.class);
        eventService = mock(EventService.class);
        procedures = mock(ProcedureService.class);
        checkoutService = new CheckoutService(
                bookingService,
                eventService,
                new BookingValidator(),
                new PaymentValidator(),
                procedures);
    }

    private static Event event(BigDecimal price) throws Exception {
        Event e = new Event();
        e.setId(1L);
        e.setTitle("Tech Talk");
        e.setEventStatus("published");
        e.setEventDate(LocalDate.now().plusDays(3));
        e.setStartTime(LocalTime.of(15, 0));
        e.setEndTime(LocalTime.of(17, 0));
        e.setRegistrationDeadline(LocalDateTime.now().plusDays(2));
        e.setTotalCapacity(50);
        e.setTicketPrice(price);
        Field f = Event.class.getDeclaredField("availableCapacity");
        f.setAccessible(true);
        f.setInt(e, 20);
        return e;
    }

    private static User student() {
        User u = new User();
        u.setId(3L);
        u.setFullName("Sara Ahmed");
        u.setEmail("sara.ahmed@campushub.edu");
        u.setRole("student");
        return u;
    }

    private static Booking booking(String ref) throws Exception {
        Booking b = new Booking();
        Field idF = Booking.class.getDeclaredField("id");
        idF.setAccessible(true);
        idF.set(b, 2001L);
        Field refF = Booking.class.getDeclaredField("bookingReference");
        refF.setAccessible(true);
        refF.set(b, ref);
        return b;
    }

    @Test
    void freeEventSkipsPaymentProcedures() throws Exception {
        when(eventService.getEventById(1L)).thenReturn(event(BigDecimal.ZERO));
        Booking created = booking("CH-FREE-1");
        when(bookingService.createBooking(eq(1L), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(created);

        BookingForm bf = new BookingForm();
        bf.setTicketQuantity(1);
        Booking result = checkoutService.checkout(1L, bf, new PaymentForm(), student());

        assertEquals("CH-FREE-1", result.getBookingReference());
        verify(procedures, never()).processPayment(anyLong(), anyString(), anyString(), anyString(), anyBoolean());
        verify(procedures, never()).requestCashPayment(anyLong(), anyLong());
    }

    @Test
    void cashCheckoutCallsRequestCashPayment() throws Exception {
        when(eventService.getEventById(1L)).thenReturn(event(new BigDecimal("100.00")));
        Booking created = booking("CH-CASH-1");
        when(bookingService.createBooking(eq(1L), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(created);
        when(bookingService.loadBookingByReference("CH-CASH-1")).thenReturn(created);

        BookingForm bf = new BookingForm();
        bf.setTicketQuantity(2);
        PaymentForm pf = new PaymentForm();
        pf.setPaymentMethod("cash");

        Booking result = checkoutService.checkout(1L, bf, pf, student());

        assertEquals("CH-CASH-1", result.getBookingReference());
        verify(procedures).requestCashPayment(2001L, 3L);
        verify(procedures, never()).processPayment(anyLong(), anyString(), anyString(), anyString(), anyBoolean());
    }

    @Test
    void declinedTestCardThrowsValidationException() throws Exception {
        when(eventService.getEventById(1L)).thenReturn(event(new BigDecimal("100.00")));
        Booking created = booking("CH-DECL-1");
        when(bookingService.createBooking(eq(1L), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(created);
        when(procedures.processPayment(2001L, "card", "0002", "Visa", false))
                .thenReturn(new ProcedureService.PaymentResult(3001L, "failed", "TXN-FAIL"));

        BookingForm bf = new BookingForm();
        bf.setTicketQuantity(1);
        PaymentForm pf = new PaymentForm();
        pf.setPaymentMethod("card");
        pf.setCardholderName("Sara Ahmed");
        pf.setCardNumber(CheckoutService.DECLINED_TEST_CARD);
        pf.setExpiry(YearMonth.now().plusYears(1).format(DateTimeFormatter.ofPattern("MM/yy")));
        pf.setCvv("123");

        assertThrows(ValidationException.class, () -> checkoutService.checkout(1L, bf, pf, student()));
    }
}
