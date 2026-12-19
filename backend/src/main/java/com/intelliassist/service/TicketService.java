package com.intelliassist.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.intelliassist.dto.CreateTicketRequest;
import com.intelliassist.dto.TicketResponse;
import com.intelliassist.dto.UpdateTicketStatusRequest;
import com.intelliassist.entity.SupportTicket;
import com.intelliassist.entity.TicketStatus;
import com.intelliassist.entity.User;
import com.intelliassist.exception.BadRequestException;
import com.intelliassist.exception.ResourceNotFoundException;
import com.intelliassist.repository.SupportTicketRepository;
import com.intelliassist.repository.UserRepository;

/** Customer ticket creation/tracking and admin ticket management. */
@Service
public class TicketService {

    private final SupportTicketRepository ticketRepository;
    private final UserRepository userRepository;

    public TicketService(SupportTicketRepository ticketRepository, UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    // ----------------------------------------------------------- customer side

    @Transactional
    public TicketResponse create(Long customerId, CreateTicketRequest request) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", customerId));
        SupportTicket ticket = new SupportTicket(customer, request.subject().trim(), request.description().trim(),
                request.category(), request.priority());
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listForCustomer(Long customerId) {
        return ticketRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(TicketResponse::from).toList();
    }

    /** The customerId in the query guarantees a customer can never read someone else's ticket. */
    @Transactional(readOnly = true)
    public TicketResponse getForCustomer(Long customerId, Long ticketId) {
        return ticketRepository.findByIdAndCustomerId(ticketId, customerId)
                .map(TicketResponse::from)
                .orElseThrow(() -> ResourceNotFoundException.of("Ticket", ticketId));
    }

    /** Customers may close their own ticket once it is resolved (or withdraw it while open). */
    @Transactional
    public TicketResponse closeByCustomer(Long customerId, Long ticketId) {
        SupportTicket ticket = ticketRepository.findByIdAndCustomerId(ticketId, customerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Ticket", ticketId));
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BadRequestException("Ticket is already closed");
        }
        ticket.setStatus(TicketStatus.CLOSED);
        return TicketResponse.from(ticket);
    }

    // -------------------------------------------------------------- admin side

    @Transactional(readOnly = true)
    public List<TicketResponse> listAll(TicketStatus status) {
        List<SupportTicket> tickets = status == null
                ? ticketRepository.findAllByOrderByCreatedAtDesc()
                : ticketRepository.findByStatusOrderByCreatedAtDesc(status);
        return tickets.stream().map(TicketResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse getById(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .map(TicketResponse::from)
                .orElseThrow(() -> ResourceNotFoundException.of("Ticket", ticketId));
    }

    @Transactional
    public TicketResponse updateStatus(Long ticketId, UpdateTicketStatusRequest request) {
        SupportTicket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> ResourceNotFoundException.of("Ticket", ticketId));
        if (ticket.getStatus() == TicketStatus.CLOSED && request.status() != TicketStatus.CLOSED) {
            throw new BadRequestException("A closed ticket cannot be reopened");
        }
        ticket.setStatus(request.status());
        if (request.adminResponse() != null && !request.adminResponse().isBlank()) {
            ticket.setAdminResponse(request.adminResponse().trim());
        }
        return TicketResponse.from(ticket);
    }
}
