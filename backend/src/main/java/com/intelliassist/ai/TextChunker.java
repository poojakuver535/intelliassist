package com.intelliassist.ai;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.intelliassist.config.RagProperties;

/**
 * Splits page text into overlapping chunks.
 *
 * Why chunk? Embedding models and prompts have size limits, and a small focused chunk gives a
 * more precise vector than a whole document. Why overlap? So a sentence cut at a chunk border
 * still appears complete in at least one chunk.
 */
@Component
public class TextChunker {

    private static final int MIN_CHUNK_LENGTH = 30;

    private final int chunkSize;
    private final int overlap;

    @Autowired
    public TextChunker(RagProperties props) {
        this(props.chunkSize(), props.chunkOverlap());
    }

    public TextChunker(int chunkSize, int overlap) {
        if (chunkSize < 100) {
            throw new IllegalArgumentException("chunkSize must be >= 100");
        }
        if (overlap < 0 || overlap >= chunkSize / 2) {
            throw new IllegalArgumentException("overlap must be >= 0 and < chunkSize/2");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    /** @param pages text of each PDF page, index 0 = page 1 */
    public List<TextChunk> chunk(List<String> pages) {
        List<TextChunk> chunks = new ArrayList<>();
        for (int p = 0; p < pages.size(); p++) {
            String text = normalize(pages.get(p));
            int start = 0;
            while (start < text.length()) {
                int end = Math.min(text.length(), start + chunkSize);
                if (end < text.length()) {
                    end = findBreak(text, start, end);
                }
                String piece = text.substring(start, end).trim();
                if (piece.length() >= MIN_CHUNK_LENGTH) {
                    chunks.add(new TextChunk(p + 1, piece));
                }
                if (end >= text.length()) {
                    break;
                }
                int next = end - overlap;
                // move the next start to the beginning of a word
                while (next > start && next < text.length() && !Character.isWhitespace(text.charAt(next - 1))) {
                    next++;
                }
                start = Math.max(next, start + 1);
            }
        }
        return chunks;
    }

    /** Prefer to cut at the end of a sentence, otherwise at a space, so we don't split words. */
    private int findBreak(String text, int start, int end) {
        int minEnd = start + chunkSize / 2;
        for (int i = end; i > minEnd; i--) {
            char c = text.charAt(i - 1);
            if ((c == '.' || c == '?' || c == '!') && Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        for (int i = end; i > minEnd; i--) {
            if (Character.isWhitespace(text.charAt(i - 1))) {
                return i;
            }
        }
        return end;
    }

    private String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        // join words hyphenated across lines, then collapse all whitespace into single spaces
        return raw.replaceAll("-\\s*\\n\\s*", "")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
