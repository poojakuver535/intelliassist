package com.intelliassist.ai;

/** One turn sent to Gemini. Gemini uses role "user" for the human and "model" for the AI. */
public record GeminiMessage(String role, String text) {

    public static GeminiMessage user(String text) {
        return new GeminiMessage("user", text);
    }

    public static GeminiMessage model(String text) {
        return new GeminiMessage("model", text);
    }
}
