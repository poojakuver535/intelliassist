package com.intelliassist.dto;

import java.util.List;

public record AdminDashboardResponse(
        long totalCustomers,
        long newCustomersLast7Days,
        long totalTickets,
        long openTickets,
        long inProgressTickets,
        long resolvedTickets,
        long closedTickets,
        long totalDocuments,
        long readyDocuments,
        long totalChunks,
        long totalConversations,
        boolean aiConfigured,
        List<TicketResponse> recentTickets) {
}
