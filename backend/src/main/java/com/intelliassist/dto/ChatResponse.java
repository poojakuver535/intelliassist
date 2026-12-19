package com.intelliassist.dto;

public record ChatResponse(Long conversationId, String conversationTitle,
                           MessageResponse userMessage, MessageResponse assistantMessage) {
}
