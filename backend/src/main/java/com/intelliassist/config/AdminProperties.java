package com.intelliassist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds app.admin.* – credentials for the bootstrap admin account (from env vars, never hardcoded). */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String email, String password, String fullName) {
}
