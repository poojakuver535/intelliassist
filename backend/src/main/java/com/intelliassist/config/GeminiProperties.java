package com.intelliassist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds app.gemini.* (API key, model names, timeouts). */
@ConfigurationProperties(prefix = "app.gemini")
public record GeminiProperties(
        String apiKey,
        String baseUrl,
        String chatModel,
        String embeddingModel,
        int embeddingDimensions,
        double temperature,
        int timeoutSeconds) {

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
