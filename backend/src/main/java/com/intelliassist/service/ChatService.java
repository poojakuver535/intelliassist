package com.intelliassist.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliassist.ai.GeminiMessage;
import com.intelliassist.ai.RagAnswer;
import com.intelliassist.ai.RagService;
import com.intelliassist.config.RagProperties;
import com.intelliassist.dto.ChatRequest;
import com.intelliassist.dto.ChatResponse;
import com.intelliassist.dto.ConversationResponse;
import com.intelliassist.dto.MessageResponse;
import com.intelliassist.dto.SourceReference;
import com.intelliassist.entity.ChatMessage;
import com.intelliassist.entity.Conversation;
import com.intelliassist.entity.MessageRole;
import com.intelliassist.exception.ResourceNotFoundException;
import com.intelliassist.repository.ChatMessageRepository;
import com.intelliassist.repository.ConversationRepository;
import com.intelliassist.repository.UserRepository;

/**
 * Orchestrates a chat turn:
 *   1. find or create the conversation (ownership checked)
 *   2. load recent history  3. save the customer's message
 *   4. run RAG + Gemini     5. save the AI answer with its sources
 *
 * The Gemini call is deliberately NOT inside a database transaction: holding a DB connection
 * open for several seconds while waiting on an external API would waste the connection pool.
 */
@Service
public class ChatService {

    private static final int TITLE_LENGTH = 60;

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final RagService ragService;
    private final RagProperties ragProperties;
    private final ObjectMapper objectMapper;

    public ChatService(ConversationRepository conversationRepository, ChatMessageRepository messageRepository,
                       UserRepository userRepository, RagService ragService, RagProperties ragProperties,
                       ObjectMapper objectMapper) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.ragService = ragService;
        this.ragProperties = ragProperties;
        this.objectMapper = objectMapper;
    }

    public ChatResponse ask(Long userId, ChatRequest request) {
        String question = request.message().trim();

        Conversation conversation = request.conversationId() == null
                ? conversationRepository.save(new Conversation(
                        userRepository.findById(userId).orElseThrow(() -> ResourceNotFoundException.of("User", userId)),
                        titleFrom(question)))
                : conversationRepository.findByIdAndUserId(request.conversationId(), userId)
                    .orElseThrow(() -> ResourceNotFoundException.of("Conversation", request.conversationId()));

        List<GeminiMessage> history = loadHistory(conversation.getId());
        ChatMessage userMessage = messageRepository.save(
                new ChatMessage(conversation, MessageRole.USER, question, null));

        RagAnswer rag = ragService.answer(question, history);

        ChatMessage assistantMessage = messageRepository.save(
                new ChatMessage(conversation, MessageRole.ASSISTANT, rag.answer(), writeSources(rag.sources())));
        conversation.touch();
        conversationRepository.save(conversation);

        return new ChatResponse(conversation.getId(), conversation.getTitle(),
                toResponse(userMessage), toResponse(assistantMessage));
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> listConversations(Long userId) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(ConversationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getMessages(Long userId, Long conversationId) {
        requireOwned(userId, conversationId);
        return messageRepository.findByConversationIdOrderByCreatedAtAscIdAsc(conversationId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public void deleteConversation(Long userId, Long conversationId) {
        Conversation conversation = requireOwned(userId, conversationId);
        messageRepository.deleteByConversationId(conversationId);
        conversationRepository.delete(conversation);
    }

    // ------------------------------------------------------------------ helpers

    private Conversation requireOwned(Long userId, Long conversationId) {
        return conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> ResourceNotFoundException.of("Conversation", conversationId));
    }

    /** Last N messages in chronological order, converted to Gemini's user/model roles. */
    private List<GeminiMessage> loadHistory(Long conversationId) {
        int limit = Math.max(0, ragProperties.historyMessages());
        if (limit == 0) {
            return List.of();
        }
        List<ChatMessage> recent = new ArrayList<>(messageRepository
                .findByConversationIdOrderByCreatedAtDescIdDesc(conversationId, PageRequest.of(0, limit)));
        Collections.reverse(recent);
        List<GeminiMessage> history = new ArrayList<>();
        for (ChatMessage m : recent) {
            history.add(m.getRole() == MessageRole.USER
                    ? GeminiMessage.user(m.getContent()) : GeminiMessage.model(m.getContent()));
        }
        // Gemini expects the conversation to start with a user turn
        while (!history.isEmpty() && !"user".equals(history.get(0).role())) {
            history.remove(0);
        }
        return history;
    }

    private MessageResponse toResponse(ChatMessage m) {
        return new MessageResponse(m.getId(), m.getRole(), m.getContent(), readSources(m.getSourcesJson()),
                m.getCreatedAt());
    }

    private String writeSources(List<SourceReference> sources) {
        try {
            return sources == null || sources.isEmpty() ? null : objectMapper.writeValueAsString(sources);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private List<SourceReference> readSources(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<SourceReference>>() { });
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    static String titleFrom(String question) {
        String oneLine = question.replaceAll("\\s+", " ").trim();
        return oneLine.length() <= TITLE_LENGTH ? oneLine : oneLine.substring(0, TITLE_LENGTH - 3) + "...";
    }
}
