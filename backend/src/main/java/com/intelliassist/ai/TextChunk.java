package com.intelliassist.ai;

/** A piece of document text plus the PDF page it came from (used for citations). */
public record TextChunk(int pageNumber, String text) {
}
