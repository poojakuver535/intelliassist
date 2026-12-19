package com.intelliassist.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.intelliassist.entity.DocumentStatus;
import com.intelliassist.entity.KnowledgeDocument;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, Long> {

    @EntityGraph(attributePaths = "uploadedBy")
    List<KnowledgeDocument> findAllByOrderByCreatedAtDesc();

    long countByStatus(DocumentStatus status);
}
