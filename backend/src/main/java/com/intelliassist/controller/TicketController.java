package com.intelliassist.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.intelliassist.dto.CreateTicketRequest;
import com.intelliassist.dto.TicketResponse;
import com.intelliassist.security.UserPrincipal;
import com.intelliassist.service.TicketService;

import jakarta.validation.Valid;

/** Customer ticket endpoints. */
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@AuthenticationPrincipal UserPrincipal principal,
                                 @Valid @RequestBody CreateTicketRequest request) {
        return ticketService.create(principal.id(), request);
    }

    @GetMapping
    public List<TicketResponse> myTickets(@AuthenticationPrincipal UserPrincipal principal) {
        return ticketService.listForCustomer(principal.id());
    }

    @GetMapping("/{id}")
    public TicketResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ticketService.getForCustomer(principal.id(), id);
    }

    @PatchMapping("/{id}/close")
    public TicketResponse close(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ticketService.closeByCustomer(principal.id(), id);
    }
}
