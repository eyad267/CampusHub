package com.campushub.controller;

import com.campushub.model.User;
import com.campushub.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model) {
        User user = (User) model.getAttribute("currentUser");
        model.addAttribute("notifications", service.latestFor(user));
        return "notifications/list";
    }

    @PostMapping("/{id}/read")
    public String markRead(@PathVariable Long id, Model model) {
        service.markRead(id, (User) model.getAttribute("currentUser"));
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllRead(Model model) {
        service.markAllRead((User) model.getAttribute("currentUser"));
        return "redirect:/notifications";
    }
}
