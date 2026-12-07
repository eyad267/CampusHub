package com.campushub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "payments")
public class Payment {

    @Id
    @Column(name = "payment_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "transaction_reference", nullable = false, length = 40)
    private String transactionReference;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(name = "payment_method", nullable = false, length = 20)
    private String paymentMethod;

    @Column(name = "payment_status", nullable = false, length = 12)
    private String paymentStatus;

    @Column(name = "payment_date")
    private LocalDateTime paymentDate;

    @Column(name = "card_brand", length = 20)
    private String cardBrand;

    @Column(name = "card_last4", length = 4)
    private String cardLast4;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Payment() {
    }

    public PaymentStatus getStatus() {
        return PaymentStatus.fromDb(paymentStatus);
    }

    public PaymentMethod getMethod() {
        return PaymentMethod.fromDb(paymentMethod);
    }

    public boolean isPaid() {
        return getStatus() == PaymentStatus.SUCCESSFUL;
    }

    public boolean isRefunded() {
        return getStatus() == PaymentStatus.REFUNDED;
    }

    public boolean isFailed() {
        return getStatus() == PaymentStatus.FAILED;
    }

    public boolean isPendingPayment() {
        return getStatus() == PaymentStatus.PENDING;
    }

    public String getCardLabel() {
        if (cardBrand == null || cardLast4 == null) {
            return getMethod() == null ? "Payment" : getMethod().name().replace('_', ' ');
        }
        return cardBrand + " •••• " + cardLast4;
    }

    public String getCurrency() {
        return "EGP";
    }

    public LocalDateTime getPaidAt() {
        return paymentDate;
    }

    public LocalDateTime getRefundedAt() {
        return isRefunded() ? updatedAt : null;
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public String getCardBrand() {
        return cardBrand;
    }

    public String getCardLast4() {
        return cardLast4;
    }
}
