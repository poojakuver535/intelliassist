package com.intelliassist.ai;

/**
 * Gemini embeddings are optimised differently for the text being stored (documents)
 * and the text being searched with (the user's question).
 */
public enum EmbeddingTaskType {
    RETRIEVAL_DOCUMENT,
    RETRIEVAL_QUERY
}
