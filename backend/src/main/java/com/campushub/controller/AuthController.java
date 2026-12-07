package com.campushub.controller;

import com.campushub.config.RoleBasedLoginSuccessHandler;
import com.campushub.dto.RegisterForm;
import com.campushub.exception.ValidationException;
import com.campushub.service.UserService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService userService;
    private final RoleBasedLoginSuccessHandler loginSuccessHandler;

    public AuthController(UserService userService, RoleBasedLoginSuccessHandler loginSuccessHandler) {
        this.userService = userService;
        this.loginSuccessHandler = loginSuccessHandler;
    }

    @GetMapping("/login")
    public String loginPage(Principal principal) {
        if (principal != null) {
            return "redirect:" + loginSuccessHandler.homeFor(principal.getName());
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Principal principal, Model model) {
        if (principal != null) {
            return "redirect:" + loginSuccessHandler.homeFor(principal.getName());
        }
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterForm());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String submitRegistration(
            @ModelAttribute("registerForm") RegisterForm registerForm,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            userService.registerStudent(registerForm);
            redirectAttributes.addFlashAttribute(
                    "registerSuccess",
                    "Account created! You can now log in with your student email and password.");
            return "redirect:/login";
        } catch (ValidationException ex) {
            model.addAttribute("registerForm", registerForm);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("fieldErrors", ex.getFieldErrors());
            return "auth/register";
        }
    }

    @org.springframework.web.bind.annotation.RequestMapping("/access-denied")
    public String accessDenied() {
        return "error/access-denied";
    }
}
