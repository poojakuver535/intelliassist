package com.intelliassist.entity;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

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

/**
 * A single message inside a Conversation.
 * For ASSISTANT messages we also store which knowledge-base chunks were used (sourcesJson),
 * so the UI can show document references when the history is reopened.
 */
@Entity
@Table(name = "chat_messages",
        indexes = @Index(name = "idx_chat_messages_conversation_created", columnList = "conversation_id, created_at"))
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_chat_messages_conversation"))
    @OnDelete(action = OnDeleteAction.CASCADE) // DB-level ON DELETE CASCADE
    private Conversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MessageRole role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** JSON array of SourceReference objects (null for USER messages). */
    @Column(name = "sources_json", columnDefinition = "TEXT")
    private String sourcesJson;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ChatMessage() {
    }

    public ChatMessage(Conversation conversation, MessageRole role, String content, String sourcesJson) {
        this.conversation = conversation;
        this.role = role;
        this.content = content;
        this.sourcesJson = sourcesJson;
    }

    public Long getId() { return id; }
    public Conversation getConversation() { return conversation; }
    public MessageRole getRole() { return role; }
    public String getContent() { return content; }
    public String getSourcesJson() { return sourcesJson; }
    public Instant getCreatedAt() { return createdAt; }
}
