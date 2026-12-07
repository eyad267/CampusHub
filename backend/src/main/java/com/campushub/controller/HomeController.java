package com.campushub.controller;

import com.campushub.service.EventService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final EventService eventService;

    public HomeController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("featuredEvents", eventService.getFeaturedEvents());
        model.addAttribute("categories", eventService.getAllCategories());
        model.addAttribute("totalEvents", eventService.countEvents());
        model.addAttribute("totalAvailableTickets", eventService.countTotalAvailableTickets());
        return "index";
    }
}
