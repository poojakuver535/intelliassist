package com.intelliassist.dto;

/** A knowledge-base chunk that was used to ground an AI answer. Shown under the answer as a citation. */
public record SourceReference(Long documentId, String documentTitle, int pageNumber, double score, String snippet) {
}
