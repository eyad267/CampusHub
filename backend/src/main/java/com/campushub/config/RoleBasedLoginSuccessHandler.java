package com.campushub.config;

import com.campushub.model.User;
import com.campushub.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class RoleBasedLoginSuccessHandler implements AuthenticationSuccessHandler {

    public static final String ADMIN_HOME = "/admin/dashboard";
    public static final String STUDENT_HOME = "/dashboard";

    private final UserRepository userRepository;

    public RoleBasedLoginSuccessHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        response.sendRedirect(request.getContextPath() + homeFor(authentication.getName()));
    }

    public String homeFor(String email) {
        Optional<User> user = userRepository.findByEmailIgnoreCase(email == null ? "" : email.trim());
        if (user.isPresent() && "ADMIN".equalsIgnoreCase(user.get().getRole())) {
            return ADMIN_HOME;
        }
        return STUDENT_HOME;
    }
}
