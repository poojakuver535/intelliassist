package com.intelliassist.ai;

import java.util.List;

import com.intelliassist.dto.SourceReference;

/** Result of the RAG pipeline: the grounded answer text and the document chunks it is based on. */
public record RagAnswer(String answer, List<SourceReference> sources) {
}
