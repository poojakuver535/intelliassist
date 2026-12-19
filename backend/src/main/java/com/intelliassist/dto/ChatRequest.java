package com.intelliassist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** conversationId is null for the first question of a new conversation. */
public record ChatRequest(
        Long conversationId,
        @NotBlank(message = "Message cannot be empty") @Size(max = 2000, message = "Message is too long (max 2000 characters)") String message) {
}
