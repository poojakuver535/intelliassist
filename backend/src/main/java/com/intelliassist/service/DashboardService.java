package com.intelliassist.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.intelliassist.ai.GeminiClient;
import com.intelliassist.dto.AdminDashboardResponse;
import com.intelliassist.dto.AdminUserResponse;
import com.intelliassist.dto.ConversationResponse;
import com.intelliassist.dto.CustomerDashboardResponse;
import com.intelliassist.dto.TicketResponse;
import com.intelliassist.entity.DocumentStatus;
import com.intelliassist.entity.Role;
import com.intelliassist.entity.TicketStatus;
import com.intelliassist.repository.ChatMessageRepository;
import com.intelliassist.repository.ConversationRepository;
import com.intelliassist.repository.DocumentChunkRepository;
import com.intelliassist.repository.KnowledgeDocumentRepository;
import com.intelliassist.repository.SupportTicketRepository;
import com.intelliassist.repository.UserRepository;

/** Read-only statistics for the customer and admin dashboards, plus the admin customer list. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final UserRepository userRepository;
    private final SupportTicketRepository ticketRepository;
    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final GeminiClient geminiClient;

    public DashboardService(UserRepository userRepository, SupportTicketRepository ticketRepository,
                            ConversationRepository conversationRepository, ChatMessageRepository messageRepository,
                            KnowledgeDocumentRepository documentRepository, DocumentChunkRepository chunkRepository,
                            GeminiClient geminiClient) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.geminiClient = geminiClient;
    }

    public CustomerDashboardResponse customerDashboard(Long userId) {
        List<TicketResponse> tickets = ticketRepository.findByCustomerIdOrderByCreatedAtDesc(userId).stream()
                .map(TicketResponse::from).toList();
        List<ConversationResponse> conversations = conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                .stream().limit(5).map(ConversationResponse::from).toList();
        return new CustomerDashboardResponse(
                conversationRepository.countByUserId(userId),
                messageRepository.countByConversationUserId(userId),
                tickets.size(),
                ticketRepository.countByCustomerIdAndStatus(userId, TicketStatus.OPEN),
                ticketRepository.countByCustomerIdAndStatus(userId, TicketStatus.IN_PROGRESS),
                ticketRepository.countByCustomerIdAndStatus(userId, TicketStatus.RESOLVED),
                tickets.stream().limit(5).toList(),
                conversations);
    }

    public AdminDashboardResponse adminDashboard() {
        Instant weekAgo = Instant.now().minus(Duration.ofDays(7));
        return new AdminDashboardResponse(
                userRepository.countByRole(Role.CUSTOMER),
                userRepository.countByRoleAndCreatedAtAfter(Role.CUSTOMER, weekAgo),
                ticketRepository.count(),
                ticketRepository.countByStatus(TicketStatus.OPEN),
                ticketRepository.countByStatus(TicketStatus.IN_PROGRESS),
                ticketRepository.countByStatus(TicketStatus.RESOLVED),
                ticketRepository.countByStatus(TicketStatus.CLOSED),
                documentRepository.count(),
                documentRepository.countByStatus(DocumentStatus.READY),
                chunkRepository.count(),
                conversationRepository.count(),
                geminiClient.isConfigured(),
                ticketRepository.findTop5ByOrderByCreatedAtDesc().stream().map(TicketResponse::from).toList());
    }

    public List<AdminUserResponse> listCustomers() {
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.CUSTOMER).stream()
                .map(u -> AdminUserResponse.from(u,
                        ticketRepository.countByCustomerId(u.getId()),
                        conversationRepository.countByUserId(u.getId())))
                .toList();
    }
}
