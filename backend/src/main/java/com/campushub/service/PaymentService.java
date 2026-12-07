package com.campushub.service;

import com.campushub.model.Payment;
import com.campushub.model.PaymentStatus;
import com.campushub.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public Optional<Payment> findForBooking(Long bookingId) {
        if (bookingId == null) {
            return Optional.empty();
        }
        List<Payment> attempts = paymentRepository.findByBookingIdOrderByIdAsc(bookingId);
        Payment best = null;
        for (Payment p : attempts) {
            if (best == null || rank(p) >= rank(best)) {
                best = p;
            }
        }
        return Optional.ofNullable(best);
    }

    public Map<Long, Payment> paymentsByBookingId() {
        Map<Long, Payment> byBooking = new HashMap<>();
        for (Payment payment : paymentRepository.findAll()) {
            Long bookingId = payment.getBooking().getId();
            Payment current = byBooking.get(bookingId);
            if (current == null || rank(payment) >= rank(current)) {
                byBooking.put(bookingId, payment);
            }
        }
        return byBooking;
    }

    public List<Payment> recentPayments(int limit) {
        return paymentRepository.findRecent(PageRequest.of(0, limit));
    }

    public BigDecimal collectedRevenue() {
        return orZero(paymentRepository.sumAmountByStatus("successful"));
    }

    public BigDecimal refundedAmount() {
        return orZero(paymentRepository.sumAmountByStatus("refunded"));
    }

    public long countPaid() {
        return paymentRepository.countByPaymentStatus("successful");
    }

    public long countRefunded() {
        return paymentRepository.countByPaymentStatus("refunded");
    }

    private static int rank(Payment p) {
        PaymentStatus s = p.getStatus();
        if (s == null) {
            return 0;
        }
        return switch (s) {
            case FAILED -> 1;
            case PENDING -> 2;
            case SUCCESSFUL -> 3;
            case REFUNDED -> 4;
        };
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
