package com.intelliassist.entity;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * A small piece (~1000 characters) of a KnowledgeDocument plus its embedding vector.
 *
 * The embedding (e.g. 768 floats) is stored as raw bytes (4 bytes per float) in a LONGBLOB.
 * At startup the VectorStore loads these vectors into memory for fast similarity search.
 */
@Entity
@Table(name = "document_chunks",
        uniqueConstraints = @UniqueConstraint(name = "uk_chunks_document_index",
                columnNames = {"document_id", "chunk_index"}))
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false, foreignKey = @ForeignKey(name = "fk_chunks_document"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private KnowledgeDocument document;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @Column(name = "page_number", nullable = false)
    private int pageNumber;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] embedding;

    protected DocumentChunk() {
    }

    public DocumentChunk(KnowledgeDocument document, int chunkIndex, int pageNumber, String content, byte[] embedding) {
        this.document = document;
        this.chunkIndex = chunkIndex;
        this.pageNumber = pageNumber;
        this.content = content;
        this.embedding = embedding;
    }

    public Long getId() { return id; }
    public KnowledgeDocument getDocument() { return document; }
    public int getChunkIndex() { return chunkIndex; }
    public int getPageNumber() { return pageNumber; }
    public String getContent() { return content; }
    public byte[] getEmbedding() { return embedding; }
}
