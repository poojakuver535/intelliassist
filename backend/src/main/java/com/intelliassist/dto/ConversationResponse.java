package com.intelliassist.dto;

import java.time.Instant;

import com.intelliassist.entity.Conversation;

public record ConversationResponse(Long id, String title, Instant createdAt, Instant updatedAt) {

    public static ConversationResponse from(Conversation c) {
        return new ConversationResponse(c.getId(), c.getTitle(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
