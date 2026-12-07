package com.campushub.service;

import com.campushub.dto.RegisterForm;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.model.User;
import com.campushub.repository.UserRepository;
import com.campushub.validator.RegistrationValidator;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.campushub.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegistrationValidator registrationValidator;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RegistrationValidator registrationValidator) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.registrationValidator = registrationValidator;
    }

    @Transactional
    public User registerStudent(RegisterForm form) {
        String cleanEmail = (form == null || form.getEmail() == null)
                ? ""
                : form.getEmail().trim().toLowerCase();
        boolean emailExists = !cleanEmail.isEmpty() && userRepository.existsByEmailIgnoreCase(cleanEmail);

        String cleanStudentId = (form == null || form.getStudentIdNumber() == null)
                ? ""
                : form.getStudentIdNumber().trim().toUpperCase();
        boolean idExists = !cleanStudentId.isEmpty() && userRepository.existsByStudentIdNumberIgnoreCase(cleanStudentId);

        registrationValidator.validate(form, emailExists, idExists);

        User user = new User();
        user.setFullName(form.getFullName().trim());
        user.setEmail(cleanEmail);
        user.setStudentIdNumber(form.getStudentIdNumber().trim().toUpperCase());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setRole("student");
        String phone = form.getPhone() == null ? "" : form.getPhone().trim();
        user.setPhone(phone.isEmpty() ? null : phone);

        return userRepository.save(user);
    }

    @Transactional
    public User createAccountByAdmin(String fullName, String email, String password,
                                     String confirmPassword, String role, String studentId, String phone) {
        java.util.Map<String, String> errors = new java.util.LinkedHashMap<>();

        String name = fullName == null ? "" : fullName.trim();
        if (name.length() < 2 || name.length() > 120) {
            errors.put("fullName", "Enter a full name (2 to 120 characters).");
        }

        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        if (cleanEmail.isEmpty() || cleanEmail.length() > 190 || !cleanEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            errors.put("email", "Enter a valid email address.");
        } else if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            errors.put("email", "An account with this email address already exists.");
        }

        String cleanRole = role == null ? "" : role.trim().toLowerCase();
        if (!cleanRole.equals("admin") && !cleanRole.equals("student")) {
            errors.put("role", "Choose Administrator or Student.");
        }

        String cleanStudentId = studentId == null ? "" : studentId.trim().toUpperCase();
        if (cleanRole.equals("student") || !cleanStudentId.isEmpty()) {
            if (!cleanStudentId.matches("^[A-Za-z0-9-]{3,30}$")) {
                errors.put("studentIdNumber", cleanRole.equals("student")
                        ? "Students need a Student ID (3 to 30 letters, numbers, or hyphens)."
                        : "Student ID can only use letters, numbers, or hyphens (3 to 30).");
            } else if (userRepository.existsByStudentIdNumberIgnoreCase(cleanStudentId)) {
                errors.put("studentIdNumber", "An account with this Student ID already exists.");
            }
        }

        String pw = password == null ? "" : password;
        if (pw.length() < 8) {
            errors.put("password", "Password must be at least 8 characters long.");
        }
        if (!pw.equals(confirmPassword == null ? "" : confirmPassword)) {
            errors.put("confirmPassword", "Passwords do not match.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted fields.", errors);
        }

        User user = new User();
        user.setFullName(name);
        user.setEmail(cleanEmail);
        user.setStudentIdNumber(cleanStudentId.isEmpty() ? null : cleanStudentId);
        user.setPasswordHash(passwordEncoder.encode(pw));
        user.setRole(cleanRole);
        String ph = phone == null ? "" : phone.trim();
        user.setPhone(ph.isEmpty() ? null : ph);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(email.trim());
    }

    @Transactional(readOnly = true)
    public User getRequiredUserByEmail(String email) {
        Optional<User> user = findByEmail(email);
        if (user.isEmpty()) {
            throw new ResourceNotFoundException("Authenticated user account could not be found.");
        }
        return user.get();
    }
}
