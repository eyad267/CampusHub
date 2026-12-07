package com.campushub.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campushub.dto.RegisterForm;
import com.campushub.exception.ValidationException;
import org.junit.jupiter.api.Test;

class RegistrationValidatorTest {

    private final RegistrationValidator validator = new RegistrationValidator();

    private static RegisterForm validForm() {
        RegisterForm form = new RegisterForm();
        form.setFullName("Sara Ahmed");
        form.setEmail("sara.new@campushub.edu");
        form.setStudentIdNumber("STU-2026-104");
        form.setPassword("StrongPass123");
        form.setConfirmPassword("StrongPass123");
        return form;
    }

    @Test
    void acceptsValidRegistration() {
        assertDoesNotThrow(() -> validator.validate(validForm(), false, false));
    }

    @Test
    void rejectsDuplicateEmailAndStudentId() {
        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> validator.validate(validForm(), true, true));
        assertTrue(ex.getFieldErrors().containsKey("email"));
        assertTrue(ex.getFieldErrors().containsKey("studentIdNumber"));
    }

    @Test
    void rejectsPasswordMismatchAndShortPassword() {
        RegisterForm form = validForm();
        form.setPassword("short");
        form.setConfirmPassword("different");
        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> validator.validate(form, false, false));
        assertTrue(ex.getFieldErrors().containsKey("password"));
        assertTrue(ex.getFieldErrors().containsKey("confirmPassword"));
    }
}
