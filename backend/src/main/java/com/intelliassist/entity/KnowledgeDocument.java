package com.intelliassist.entity;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A PDF uploaded by an admin into the knowledge base. Its text lives in DocumentChunk rows. */
@Entity
@Table(name = "knowledge_documents",
        indexes = @Index(name = "idx_documents_status", columnList = "status"))
public class KnowledgeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "page_count")
    private int pageCount;

    @Column(name = "chunk_count")
    private int chunkCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentStatus status = DocumentStatus.PROCESSING;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by", foreignKey = @ForeignKey(name = "fk_documents_uploaded_by"))
    private User uploadedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected KnowledgeDocument() {
    }

    public KnowledgeDocument(String title, String fileName, long fileSize, User uploadedBy) {
        this.title = title;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.uploadedBy = uploadedBy;
        this.status = DocumentStatus.PROCESSING;
    }

    public void markReady(int pageCount, int chunkCount) {
        this.pageCount = pageCount;
        this.chunkCount = chunkCount;
        this.status = DocumentStatus.READY;
        this.errorMessage = null;
    }

    public void markFailed(String error) {
        this.status = DocumentStatus.FAILED;
        this.errorMessage = error == null ? "Unknown error"
                : error.length() > 500 ? error.substring(0, 500) : error;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getFileName() { return fileName; }
    public long getFileSize() { return fileSize; }
    public int getPageCount() { return pageCount; }
    public int getChunkCount() { return chunkCount; }
    public DocumentStatus getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public User getUploadedBy() { return uploadedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
