package com.campushub.validator;

import com.campushub.dto.RegisterForm;
import com.campushub.exception.ValidationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class RegistrationValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern STUDENT_ID_PATTERN = Pattern.compile("^[A-Za-z0-9-]{3,30}$");

    public void validate(RegisterForm form, boolean emailAlreadyExists, boolean studentIdAlreadyExists) {
        if (form == null) {
            throw new ValidationException("Registration form is missing.");
        }

        Map<String, String> errors = new LinkedHashMap<>();

        String name = form.getFullName() == null ? "" : form.getFullName().trim();
        if (name.length() < 2 || name.length() > 120) {
            errors.put("fullName", "Please enter your full name (2 to 120 characters).");
        }

        String email = form.getEmail() == null ? "" : form.getEmail().trim().toLowerCase();
        if (email.isEmpty() || email.length() > 190 || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "Please enter a valid student email address.");
        } else if (emailAlreadyExists) {
            errors.put("email", "An account with this email address already exists.");
        }

        String studentId = form.getStudentIdNumber() == null ? "" : form.getStudentIdNumber().trim().toUpperCase();
        if (!STUDENT_ID_PATTERN.matcher(studentId).matches()) {
            errors.put("studentIdNumber", "Enter a valid Student ID (3 to 30 letters, numbers, or hyphens).");
        } else if (studentIdAlreadyExists) {
            errors.put("studentIdNumber", "An account with this Student ID already exists.");
        }

        String password = form.getPassword() == null ? "" : form.getPassword();
        if (password.length() < 8) {
            errors.put("password", "Password must be at least 8 characters long.");
        }

        String confirmPassword = form.getConfirmPassword() == null ? "" : form.getConfirmPassword();
        if (!password.equals(confirmPassword)) {
            errors.put("confirmPassword", "Passwords do not match.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted fields below.", errors);
        }
    }
}
