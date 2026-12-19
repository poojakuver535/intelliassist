package com.intelliassist.dto;

/** Returned after a successful login/registration. The React app stores the token and sends it on every request. */
public record AuthResponse(String token, String tokenType, long expiresInMs, UserResponse user) {

    public static AuthResponse bearer(String token, long expiresInMs, UserResponse user) {
        return new AuthResponse(token, "Bearer", expiresInMs, user);
    }
}
