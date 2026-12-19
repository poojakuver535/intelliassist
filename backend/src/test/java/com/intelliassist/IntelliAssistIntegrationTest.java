package com.intelliassist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliassist.ai.EmbeddingTaskType;
import com.intelliassist.ai.GeminiClient;
import com.intelliassist.ai.GeminiMessage;
import com.intelliassist.util.VectorUtils;

/**
 * End-to-end test through real HTTP layer, security, services, JPA (H2) and the RAG pipeline.
 * Only the external Gemini API is replaced by a Mockito mock. Its fake embeddings are a simple
 * "bag of words" hash, so questions sharing words with a chunk really do retrieve that chunk.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IntelliAssistIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private GeminiClient gemini;

    @BeforeEach
    void fakeGemini() {
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.embed(anyString(), any())).thenAnswer(inv -> fakeEmbedding(inv.getArgument(0)));
        when(gemini.embedBatch(anyList(), any(), any())).thenAnswer(inv -> {
            List<String> texts = inv.getArgument(0);
            List<float[]> out = new ArrayList<>();
            texts.forEach(t -> out.add(fakeEmbedding(t)));
            return out;
        });
        when(gemini.generate(anyString(), anyList())).thenReturn("You can request a refund within 30 days [1].");
    }

    @Test
    void customerJourney_registerLoginTicketAndAdminWorkflow() throws Exception {
        String customerToken = register("Ravi Kumar", "ravi@example.com", "Password123");

        // validation errors come back as 400 with field messages
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("fullName", "", "email", "bad", "password", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());

        // duplicate email -> 409
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("fullName", "Ravi", "email", "ravi@example.com", "password", "Password123"))))
                .andExpect(status().isConflict());

        // wrong password -> 401
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "ravi@example.com", "password", "WrongPass1"))))
                .andExpect(status().isUnauthorized());

        // no token -> 401, customer token on admin API -> 403
        mockMvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", bearer(customerToken)))
                .andExpect(status().isForbidden());

        // create + list ticket
        MvcResult created = mockMvc.perform(post("/api/tickets").header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("subject", "Payment failed twice", "description",
                                "My card was charged but the order failed.", "category", "BILLING", "priority", "HIGH"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long ticketId = readJson(created).get("id").asLong();

        mockMvc.perform(get("/api/tickets").header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // another customer cannot see it
        String otherToken = register("Other Person", "other@example.com", "Password123");
        mockMvc.perform(get("/api/tickets/" + ticketId).header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());

        // admin updates the status, customer sees it
        String adminToken = login("admin@test.local", "AdminPass123");
        mockMvc.perform(patch("/api/admin/tickets/" + ticketId + "/status").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "RESOLVED", "adminResponse", "Refund issued."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        mockMvc.perform(get("/api/tickets/" + ticketId).header("Authorization", bearer(customerToken)))
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.adminResponse").value("Refund issued."));

        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'ravi@example.com')].ticketCount").value(1));
    }

    @Test
    void ragJourney_adminUploadsPdf_customerGetsGroundedAnswerWithReferences() throws Exception {
        String adminToken = login("admin@test.local", "AdminPass123");

        MockMultipartFile pdf = new MockMultipartFile("file", "policies.pdf", "application/pdf", buildPdf(
                "Shipping information: standard orders are delivered within five business days across India.",
                "Refund policy: customers can request a full refund within 30 days of purchase by contacting support."));
        mockMvc.perform(multipart("/api/admin/documents").file(pdf).param("title", "Company Policies")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.pageCount").value(2))
                .andExpect(jsonPath("$.chunkCount").value(2));

        // a non-PDF is rejected
        mockMvc.perform(multipart("/api/admin/documents")
                        .file(new MockMultipartFile("file", "notes.pdf", "application/pdf", "hello".getBytes()))
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());

        String customerToken = register("Anita Shah", "anita@example.com", "Password123");
        MvcResult chat = mockMvc.perform(post("/api/chat").header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("message", "How many days do I have to request a refund?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assistantMessage.content").value("You can request a refund within 30 days [1]."))
                .andExpect(jsonPath("$.assistantMessage.sources[0].documentTitle").value("Company Policies"))
                .andExpect(jsonPath("$.assistantMessage.sources[0].pageNumber").value(2))
                .andReturn();
        long conversationId = readJson(chat).get("conversationId").asLong();

        // the refund chunk (page 2) was retrieved and placed first in the prompt sent to Gemini
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<GeminiMessage>> captor = ArgumentCaptor.forClass(List.class);
        verify(gemini).generate(anyString(), captor.capture());
        String prompt = captor.getValue().get(captor.getValue().size() - 1).text();
        assertThat(prompt).contains("[1] (Source: Company Policies, page 2)").contains("Refund policy");

        // conversation history is persisted
        mockMvc.perform(get("/api/conversations").header("Authorization", bearer(customerToken)))
                .andExpect(jsonPath("$[0].id").value(conversationId));
        mockMvc.perform(get("/api/conversations/" + conversationId + "/messages")
                        .header("Authorization", bearer(customerToken)))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].role").value("USER"))
                .andExpect(jsonPath("$[1].role").value("ASSISTANT"))
                .andExpect(jsonPath("$[1].sources[0].pageNumber").value(2));
    }

    // ------------------------------------------------------------------ helpers

    private String register(String name, String email, String password) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("fullName", name, "email", email, "password", password))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(r).get("token").asText();
    }

    private String login(String email, String password) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return readJson(r).get("token").asText();
    }

    private String json(Object o) throws Exception {
        return objectMapper.writeValueAsString(o);
    }

    private JsonNode readJson(MvcResult r) throws Exception {
        return objectMapper.readTree(r.getResponse().getContentAsString());
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    /** Deterministic stand-in for a real embedding: hashed bag of words, normalised. */
    static float[] fakeEmbedding(String text) {
        float[] v = new float[64];
        for (String word : text.toLowerCase().split("[^a-z0-9]+")) {
            if (word.length() > 3) {
                v[Math.floorMod(word.hashCode(), 64)] += 1f;
            }
        }
        return VectorUtils.normalize(v);
    }

    private static byte[] buildPdf(String... pages) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String text : pages) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, 10);
                    cs.newLineAtOffset(40, 700);
                    cs.showText(text);
                    cs.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
