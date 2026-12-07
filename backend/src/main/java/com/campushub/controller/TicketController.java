package com.campushub.controller;

import com.campushub.model.Ticket;
import com.campushub.model.User;
import com.campushub.service.TicketService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
@org.springframework.web.bind.annotation.RequestMapping("/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public String myTickets(Model model) {
        User student = (User) model.getAttribute("currentUser");
        model.addAttribute("tickets", ticketService.ticketsForStudent(student));
        return "tickets/list";
    }

    @GetMapping("/{code}")
    public String ticket(@PathVariable String code, Model model) {
        User student = (User) model.getAttribute("currentUser");
        model.addAttribute("ticket", ticketService.getTicketForOwner(code, student));
        return "tickets/detail";
    }

    @GetMapping(value = "/{code}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@PathVariable String code, Model model) {
        User student = (User) model.getAttribute("currentUser");
        Ticket ticket = ticketService.getTicketForOwner(code, student);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG)
                .body(ticketService.qrPng(ticket, 280));
    }
}
