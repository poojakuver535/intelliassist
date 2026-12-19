package com.intelliassist.dto;

import java.time.Instant;

import com.intelliassist.entity.DocumentStatus;
import com.intelliassist.entity.KnowledgeDocument;

public record DocumentResponse(Long id, String title, String fileName, long fileSize, int pageCount,
                               int chunkCount, DocumentStatus status, String errorMessage,
                               String uploadedBy, Instant createdAt) {

    public static DocumentResponse from(KnowledgeDocument d) {
        String uploader = d.getUploadedBy() == null ? null : d.getUploadedBy().getFullName();
        return new DocumentResponse(d.getId(), d.getTitle(), d.getFileName(), d.getFileSize(), d.getPageCount(),
                d.getChunkCount(), d.getStatus(), d.getErrorMessage(), uploader, d.getCreatedAt());
    }
}
