package com.intelliassist.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.intelliassist.ai.GeminiClient;
import com.intelliassist.ai.VectorStore;

/** Public health check: quick way to confirm the backend is up (used in README and Postman). */
@RestController
public class HealthController {

    private final GeminiClient geminiClient;
    private final VectorStore vectorStore;

    public HealthController(GeminiClient geminiClient, VectorStore vectorStore) {
        this.geminiClient = geminiClient;
        this.vectorStore = vectorStore;
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "aiConfigured", geminiClient.isConfigured(),
                "indexedChunks", vectorStore.size());
    }
}
