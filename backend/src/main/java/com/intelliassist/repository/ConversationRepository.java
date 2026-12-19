package com.intelliassist.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.intelliassist.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    List<Conversation> findByUserIdOrderByUpdatedAtDesc(Long userId);

    /** Ownership check built into the query: a user can only load their own conversation. */
    Optional<Conversation> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
