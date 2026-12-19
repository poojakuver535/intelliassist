package com.intelliassist.dto;

import com.intelliassist.entity.TicketCategory;
import com.intelliassist.entity.TicketPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank(message = "Subject is required") @Size(min = 5, max = 150, message = "Subject must be 5-150 characters") String subject,
        @NotBlank(message = "Description is required") @Size(min = 10, max = 5000, message = "Description must be 10-5000 characters") String description,
        @NotNull(message = "Category is required") TicketCategory category,
        @NotNull(message = "Priority is required") TicketPriority priority) {
}
