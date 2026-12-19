package com.intelliassist.dto;

import java.time.Instant;

import com.intelliassist.entity.User;

/** Customer row in the admin "Users" table, with activity counts. */
public record AdminUserResponse(Long id, String fullName, String email, String phone, String company,
                                Instant createdAt, long ticketCount, long conversationCount) {

    public static AdminUserResponse from(User u, long tickets, long conversations) {
        return new AdminUserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getCompany(),
                u.getCreatedAt(), tickets, conversations);
    }
}
