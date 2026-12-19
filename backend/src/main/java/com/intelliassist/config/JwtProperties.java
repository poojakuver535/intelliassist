package com.intelliassist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds app.jwt.* from application.yml into a type-safe record. */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMs) {
}
