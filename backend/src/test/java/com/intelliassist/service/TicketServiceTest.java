package com.intelliassist.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.intelliassist.dto.TicketResponse;
import com.intelliassist.dto.UpdateTicketStatusRequest;
import com.intelliassist.entity.Role;
import com.intelliassist.entity.SupportTicket;
import com.intelliassist.entity.TicketCategory;
import com.intelliassist.entity.TicketPriority;
import com.intelliassist.entity.TicketStatus;
import com.intelliassist.entity.User;
import com.intelliassist.exception.BadRequestException;
import com.intelliassist.exception.ResourceNotFoundException;
import com.intelliassist.repository.SupportTicketRepository;
import com.intelliassist.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private SupportTicketRepository ticketRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private TicketService ticketService;

    private SupportTicket newTicket() {
        User customer = new User("Pooja", "pooja@example.com", "hash", Role.CUSTOMER);
        return new SupportTicket(customer, "Cannot log in", "I get an error on login", TicketCategory.ACCOUNT,
                TicketPriority.HIGH);
    }

    @Test
    void updateStatus_changesStatus_andStoresAdminResponse() {
        SupportTicket ticket = newTicket();
        when(ticketRepository.findById(5L)).thenReturn(Optional.of(ticket));

        TicketResponse response = ticketService.updateStatus(5L,
                new UpdateTicketStatusRequest(TicketStatus.IN_PROGRESS, "  Looking into it  "));

        assertThat(response.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(response.adminResponse()).isEqualTo("Looking into it");
    }

    @Test
    void updateStatus_closedTicketCannotBeReopened() {
        SupportTicket ticket = newTicket();
        ticket.setStatus(TicketStatus.CLOSED);
        when(ticketRepository.findById(5L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.updateStatus(5L, new UpdateTicketStatusRequest(TicketStatus.OPEN, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getForCustomer_otherCustomersTicket_isNotFound() {
        when(ticketRepository.findByIdAndCustomerId(9L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getForCustomer(1L, 9L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
