package com.campushub.validator;

import com.campushub.dto.PaymentForm;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PaymentValidator {

    private static final int MIN_CARD_DIGITS = 13;
    private static final int MAX_CARD_DIGITS = 19;

    public Map<String, String> validate(PaymentForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (form == null) {
            errors.put("cardNumber", "Enter your card details.");
            return errors;
        }

        String name = trim(form.getCardholderName());
        if (name.length() < 3) {
            errors.put("cardholderName", "Enter the name printed on the card.");
        } else if (name.length() > 120) {
            errors.put("cardholderName", "Cardholder name is too long.");
        }

        String digits = normalizeCardNumber(form.getCardNumber());
        if (digits.length() < MIN_CARD_DIGITS || digits.length() > MAX_CARD_DIGITS) {
            errors.put("cardNumber", "Card number must be between 13 and 19 digits.");
        } else if (!passesLuhnCheck(digits)) {
            errors.put("cardNumber", "That card number is not valid. Please check the digits.");
        }

        YearMonth expiry = parseExpiry(form.getExpiry());
        if (expiry == null) {
            errors.put("expiry", "Enter the expiry date as MM/YY.");
        } else if (expiry.isBefore(YearMonth.now())) {
            errors.put("expiry", "This card has expired.");
        } else if (expiry.isAfter(YearMonth.now().plusYears(20))) {
            errors.put("expiry", "Check the expiry year.");
        }

        String cvv = trim(form.getCvv());
        if (!cvv.matches("\\d{3,4}")) {
            errors.put("cvv", "CVV must be 3 or 4 digits.");
        }

        return errors;
    }

    public static String normalizeCardNumber(String cardNumber) {
        if (cardNumber == null) {
            return "";
        }
        return cardNumber.replaceAll("\\D", "");
    }

    public static String detectBrand(String digits) {
        if (digits == null || digits.isEmpty()) {
            return "Card";
        }
        if (digits.startsWith("4")) {
            return "Visa";
        }
        if (digits.startsWith("34") || digits.startsWith("37")) {
            return "American Express";
        }
        if (digits.startsWith("5") || digits.startsWith("2")) {
            return "Mastercard";
        }
        if (digits.startsWith("6")) {
            return "Discover";
        }
        return "Card";
    }

    public static YearMonth parseExpiry(String value) {
        String raw = trim(value).replaceAll("[^0-9]", "");
        if (raw.length() != 4 && raw.length() != 6) {
            return null;
        }
        try {
            int month = Integer.parseInt(raw.substring(0, 2));
            int yearPart = Integer.parseInt(raw.substring(2));
            int year = raw.length() == 4 ? 2000 + yearPart : yearPart;
            if (month < 1 || month > 12) {
                return null;
            }
            return YearMonth.of(year, month);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static boolean passesLuhnCheck(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
