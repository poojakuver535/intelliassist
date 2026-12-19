package com.intelliassist.dto;

import java.time.Instant;

import com.intelliassist.entity.SupportTicket;
import com.intelliassist.entity.TicketCategory;
import com.intelliassist.entity.TicketPriority;
import com.intelliassist.entity.TicketStatus;

public record TicketResponse(Long id, String subject, String description, TicketCategory category,
                             TicketPriority priority, TicketStatus status, String adminResponse,
                             Long customerId, String customerName, String customerEmail,
                             Instant createdAt, Instant updatedAt) {

    public static TicketResponse from(SupportTicket t) {
        return new TicketResponse(t.getId(), t.getSubject(), t.getDescription(), t.getCategory(),
                t.getPriority(), t.getStatus(), t.getAdminResponse(),
                t.getCustomer().getId(), t.getCustomer().getFullName(), t.getCustomer().getEmail(),
                t.getCreatedAt(), t.getUpdatedAt());
    }
}
