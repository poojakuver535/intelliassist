package com.intelliassist.ai;

/** A vector-store hit with its cosine-similarity score (higher = more relevant). */
public record SearchResult(VectorEntry entry, double score) {
}
