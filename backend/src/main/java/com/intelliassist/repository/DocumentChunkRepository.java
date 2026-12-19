package com.intelliassist.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.intelliassist.entity.DocumentChunk;
import com.intelliassist.entity.DocumentStatus;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    /** Loads every chunk of every READY document, with its document, in one query (used at startup). */
    @Query("select c from DocumentChunk c join fetch c.document d where d.status = :status")
    List<DocumentChunk> findAllWithDocumentByStatus(@Param("status") DocumentStatus status);

    @Transactional
    @Modifying
    @Query("delete from DocumentChunk c where c.document.id = :documentId")
    void deleteByDocumentId(@Param("documentId") Long documentId);

    long countByDocumentId(Long documentId);
}
