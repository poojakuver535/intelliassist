package com.intelliassist.dto;

import com.intelliassist.entity.TicketStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTicketStatusRequest(
        @NotNull(message = "Status is required") TicketStatus status,
        @Size(max = 5000) String adminResponse) {
}
