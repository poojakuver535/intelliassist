package com.intelliassist.ai;

/** One searchable item in the vector store: a chunk's text, where it came from and its embedding. */
public record VectorEntry(Long chunkId, Long documentId, String documentTitle, int pageNumber,
                          String content, float[] vector) {
}
