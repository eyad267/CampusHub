package com.campushub.controller;

import com.campushub.model.User;
import com.campushub.service.NotificationService;
import com.campushub.service.UserService;
import java.security.Principal;
import java.util.Optional;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CurrentUserAdvice {

    private final UserService userService;

    private final NotificationService notificationService;

    public CurrentUserAdvice(UserService userService, NotificationService notificationService) {
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @ModelAttribute("unreadNotifications")
    public long unreadNotifications(Principal principal) {
        if (principal == null) {
            return 0;
        }
        return userService.findByEmail(principal.getName())
                .map(notificationService::unreadCount)
                .orElse(0L);
    }

    @ModelAttribute("currentUser")
    public User currentUser(Principal principal) {
        if (principal == null) {
            return null;
        }
        Optional<User> user = userService.findByEmail(principal.getName());
        if (user.isEmpty()) {
            return null;
        }
        return user.get();
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin(Principal principal) {
        if (principal == null) {
            return false;
        }
        return userService.findByEmail(principal.getName())
                .map(user -> "ADMIN".equalsIgnoreCase(user.getRole()))
                .orElse(false);
    }
}
