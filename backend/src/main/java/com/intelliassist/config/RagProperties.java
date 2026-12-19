package com.intelliassist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds app.rag.* – tuning knobs for chunking and retrieval. */
@ConfigurationProperties(prefix = "app.rag")
public record RagProperties(
        int chunkSize,
        int chunkOverlap,
        int topK,
        double minScore,
        int historyMessages) {
}
