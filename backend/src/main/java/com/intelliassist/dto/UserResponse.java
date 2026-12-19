package com.intelliassist.dto;

import java.time.Instant;

import com.intelliassist.entity.Role;
import com.intelliassist.entity.User;

/** Safe view of a User – note that the password hash is never included. */
public record UserResponse(Long id, String fullName, String email, Role role,
                           String phone, String company, Instant createdAt) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(),
                u.getPhone(), u.getCompany(), u.getCreatedAt());
    }
}
