package com.intelliassist.ai;

import java.util.List;

/**
 * Abstraction over "a place where we store vectors and find the nearest ones".
 * The current implementation is in-memory (backed by MySQL for persistence). Because the rest of the
 * code depends only on this interface, it could be swapped for Qdrant, pgvector, Pinecone or
 * MySQL HeatWave without touching the RAG logic.
 */
public interface VectorStore {

    void addAll(List<VectorEntry> entries);

    void removeDocument(Long documentId);

    List<SearchResult> search(float[] queryVector, int topK, double minScore);

    int size();

    void clear();
}
