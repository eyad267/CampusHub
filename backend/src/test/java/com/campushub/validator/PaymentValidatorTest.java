package com.campushub.validator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campushub.dto.PaymentForm;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaymentValidatorTest {

    private final PaymentValidator validator = new PaymentValidator();

    private static PaymentForm validCardForm() {
        PaymentForm form = new PaymentForm();
        form.setCardholderName("Sara Ahmed");
        form.setCardNumber("4242 4242 4242 4242");
        form.setExpiry(YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy")));
        form.setCvv("123");
        return form;
    }

    @Test
    void acceptsValidLuhnCard() {
        Map<String, String> errors = validator.validate(validCardForm());
        assertTrue(errors.isEmpty(), () -> "Unexpected errors: " + errors);
    }

    @Test
    void rejectsInvalidLuhnChecksum() {
        PaymentForm form = validCardForm();
        form.setCardNumber("4242 4242 4242 4243");
        Map<String, String> errors = validator.validate(form);
        assertTrue(errors.containsKey("cardNumber"));
    }

    @Test
    void rejectsExpiredCard() {
        PaymentForm form = validCardForm();
        form.setExpiry("01/20");
        Map<String, String> errors = validator.validate(form);
        assertEquals("This card has expired.", errors.get("expiry"));
    }

    @Test
    void detectsCardBrands() {
        assertEquals("Visa", PaymentValidator.detectBrand("4242424242424242"));
        assertEquals("Mastercard", PaymentValidator.detectBrand("5555555555554444"));
        assertEquals("American Express", PaymentValidator.detectBrand("378282246310005"));
    }
}
