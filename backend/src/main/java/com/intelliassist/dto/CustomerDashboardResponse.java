package com.intelliassist.dto;

import java.util.List;

public record CustomerDashboardResponse(
        long totalConversations,
        long totalMessages,
        long totalTickets,
        long openTickets,
        long inProgressTickets,
        long resolvedTickets,
        List<TicketResponse> recentTickets,
        List<ConversationResponse> recentConversations) {
}
