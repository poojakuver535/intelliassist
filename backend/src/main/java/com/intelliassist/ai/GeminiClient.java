package com.intelliassist.ai;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliassist.config.GeminiProperties;
import com.intelliassist.exception.AiServiceException;
import com.intelliassist.util.VectorUtils;

/**
 * Thin HTTP client for the Google Gemini REST API (no SDK, so every request is visible and explainable).
 *
 *  - embed / embedBatch : POST /models/{embeddingModel}:embedContent | :batchEmbedContents
 *  - generate           : POST /models/{chatModel}:generateContent
 *
 * The API key is sent in the "x-goog-api-key" header (never in the URL, so it doesn't end up in logs).
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    /** Gemini accepts at most 100 texts per batchEmbedContents call. */
    static final int MAX_BATCH = 100;

    private final GeminiProperties props;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GeminiClient(GeminiProperties props, RestClient.Builder builder, ObjectMapper objectMapper) {
        this.props = props;
        this.objectMapper = objectMapper;
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(Math.max(10, props.timeoutSeconds())));
        this.restClient = builder
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public boolean isConfigured() {
        return props.isConfigured();
    }

    /** Embeds a single text (used for the user's question). Returns a normalised vector. */
    public float[] embed(String text, EmbeddingTaskType taskType) {
        requireConfigured();
        Map<String, Object> body = embedRequest(text, taskType, null);
        JsonNode response = post("/models/" + props.embeddingModel() + ":embedContent", body);
        return toVector(response.path("embedding").path("values"));
    }

    /** Embeds many texts (used when indexing a PDF), splitting into batches of 100. */
    public List<float[]> embedBatch(List<String> texts, EmbeddingTaskType taskType, String title) {
        requireConfigured();
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (int start = 0; start < texts.size(); start += MAX_BATCH) {
            List<String> slice = texts.subList(start, Math.min(texts.size(), start + MAX_BATCH));
            List<Map<String, Object>> requests = new ArrayList<>();
            for (String text : slice) {
                Map<String, Object> req = embedRequest(text, taskType, title);
                req.put("model", "models/" + props.embeddingModel());
                requests.add(req);
            }
            JsonNode response = post("/models/" + props.embeddingModel() + ":batchEmbedContents",
                    Map.of("requests", requests));
            JsonNode embeddings = response.path("embeddings");
            if (!embeddings.isArray() || embeddings.size() != slice.size()) {
                throw new AiServiceException("Gemini returned an unexpected number of embeddings");
            }
            for (JsonNode e : embeddings) {
                vectors.add(toVector(e.path("values")));
            }
            log.debug("Embedded batch {}-{}", start, start + slice.size());
        }
        return vectors;
    }

    /**
     * Asks the chat model for an answer.
     *
     * @param systemInstruction rules the model must follow (our grounding instructions)
     * @param contents          previous turns + the final user turn (which contains the retrieved context)
     */
    public String generate(String systemInstruction, List<GeminiMessage> contents) {
        requireConfigured();
        List<Map<String, Object>> parts = new ArrayList<>();
        for (GeminiMessage m : contents) {
            parts.add(Map.of("role", m.role(), "parts", List.of(Map.of("text", m.text()))));
        }
        Map<String, Object> body = new HashMap<>();
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
        body.put("contents", parts);
        body.put("generationConfig", Map.of("temperature", props.temperature()));

        JsonNode response = post("/models/" + props.chatModel() + ":generateContent", body);

        JsonNode candidate = response.path("candidates").path(0);
        StringBuilder answer = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            // Newer models may return "thought" parts; we only show the final text to the customer.
            if (part.path("thought").asBoolean(false)) {
                continue;
            }
            answer.append(part.path("text").asText(""));
        }
        if (answer.isEmpty()) {
            String reason = candidate.path("finishReason").asText(
                    response.path("promptFeedback").path("blockReason").asText("UNKNOWN"));
            throw new AiServiceException("Gemini returned no answer (reason: " + reason + ")");
        }
        return answer.toString().trim();
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, Object> embedRequest(String text, EmbeddingTaskType taskType, String title) {
        Map<String, Object> req = new HashMap<>();
        req.put("content", Map.of("parts", List.of(Map.of("text", text))));
        req.put("taskType", taskType.name());
        req.put("outputDimensionality", props.embeddingDimensions());
        if (title != null && !title.isBlank() && taskType == EmbeddingTaskType.RETRIEVAL_DOCUMENT) {
            req.put("title", title);
        }
        return req;
    }

    private JsonNode post(String path, Object body) {
        try {
            String json = restClient.post()
                    .uri(path)
                    .header("x-goog-api-key", props.apiKey())
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(json == null ? "{}" : json);
        } catch (RestClientResponseException e) {
            throw new AiServiceException("Gemini API error " + e.getStatusCode().value() + ": "
                    + extractGoogleError(e.getResponseBodyAsString()), e);
        } catch (ResourceAccessException e) {
            throw new AiServiceException("Could not reach Gemini API (network/timeout): " + e.getMessage(), e);
        } catch (AiServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new AiServiceException("Unexpected error calling Gemini: " + e.getMessage(), e);
        }
    }

    private String extractGoogleError(String body) {
        try {
            String msg = objectMapper.readTree(body).path("error").path("message").asText();
            return msg.isBlank() ? body : msg;
        } catch (Exception ignored) {
            return body;
        }
    }

    private float[] toVector(JsonNode values) {
        if (!values.isArray() || values.isEmpty()) {
            throw new AiServiceException("Gemini returned an empty embedding");
        }
        float[] v = new float[values.size()];
        for (int i = 0; i < v.length; i++) {
            v[i] = (float) values.get(i).asDouble();
        }
        // Google recommends normalising embeddings when outputDimensionality < 3072.
        return VectorUtils.normalize(v);
    }

    private void requireConfigured() {
        if (!props.isConfigured()) {
            throw new AiServiceException("AI is not configured: set GEMINI_API_KEY in backend/.env and restart");
        }
    }
}
