package com.intelliassist.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds app.cors.allowed-origins (comma separated list in the env var). */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
