package com.intelliassist.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.intelliassist.entity.SupportTicket;
import com.intelliassist.entity.TicketStatus;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    List<SupportTicket> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<SupportTicket> findByIdAndCustomerId(Long id, Long customerId);

    /** @EntityGraph loads the customer in the same query (avoids the N+1 problem in the admin list). */
    @EntityGraph(attributePaths = "customer")
    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "customer")
    List<SupportTicket> findByStatusOrderByCreatedAtDesc(TicketStatus status);

    @EntityGraph(attributePaths = "customer")
    List<SupportTicket> findTop5ByOrderByCreatedAtDesc();

    long countByStatus(TicketStatus status);

    long countByCustomerId(Long customerId);

    long countByCustomerIdAndStatus(Long customerId, TicketStatus status);
}
