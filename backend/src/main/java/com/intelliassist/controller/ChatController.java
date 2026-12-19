package com.intelliassist.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.intelliassist.dto.ChatRequest;
import com.intelliassist.dto.ChatResponse;
import com.intelliassist.dto.ConversationResponse;
import com.intelliassist.dto.MessageResponse;
import com.intelliassist.security.UserPrincipal;
import com.intelliassist.service.ChatService;

import jakarta.validation.Valid;

/** AI chat + conversation history for customers. */
@RestController
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /** Ask the AI a question. Send conversationId = null to start a new conversation. */
    @PostMapping("/api/chat")
    public ChatResponse ask(@AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody ChatRequest request) {
        return chatService.ask(principal.id(), request);
    }

    @GetMapping("/api/conversations")
    public List<ConversationResponse> conversations(@AuthenticationPrincipal UserPrincipal principal) {
        return chatService.listConversations(principal.id());
    }

    @GetMapping("/api/conversations/{id}/messages")
    public List<MessageResponse> messages(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return chatService.getMessages(principal.id(), id);
    }

    @DeleteMapping("/api/conversations/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        chatService.deleteConversation(principal.id(), id);
        return ResponseEntity.noContent().build();
    }
}
