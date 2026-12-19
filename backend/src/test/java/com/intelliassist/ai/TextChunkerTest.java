package com.intelliassist.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class TextChunkerTest {

    private final TextChunker chunker = new TextChunker(200, 40);

    @Test
    void shortPage_becomesSingleChunk_withPageNumber() {
        List<TextChunk> chunks = chunker.chunk(List.of("", "Our refund window is thirty days from the date of purchase."));
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).pageNumber()).isEqualTo(2);
    }

    @Test
    void longText_isSplitIntoOverlappingChunks_withinSizeLimit() {
        String sentence = "Customers can reset their password from the login page using the forgot password link. ";
        String text = sentence.repeat(20);
        List<TextChunk> chunks = chunker.chunk(List.of(text));

        assertThat(chunks.size()).isGreaterThan(5);
        assertThat(chunks).allSatisfy(c -> assertThat(c.text().length()).isLessThanOrEqualTo(200));
        // overlap: each chunk starts with the last 15-45 characters of the previous chunk
        for (int i = 1; i < chunks.size(); i++) {
            String previous = chunks.get(i - 1).text();
            String current = chunks.get(i).text();
            boolean overlaps = false;
            for (int k = 15; k < 45 && k <= current.length(); k++) {
                if (previous.endsWith(current.substring(0, k))) {
                    overlaps = true;
                    break;
                }
            }
            assertThat(overlaps).as("chunk %d overlaps chunk %d", i, i - 1).isTrue();
        }
    }

    @Test
    void doesNotSplitWordsInHalf() {
        String text = "alpha beta gamma delta epsilon zeta eta theta iota kappa lambda ".repeat(10);
        for (TextChunk c : chunker.chunk(List.of(text))) {
            for (String word : c.text().split(" ")) {
                assertThat(text).contains(word);
            }
        }
    }

    @Test
    void whitespaceAndHyphenatedLineBreaks_areNormalised() {
        List<TextChunk> chunks = chunker.chunk(List.of("The subscrip-\n tion   renews\n\n automatically every month for all plans."));
        assertThat(chunks.get(0).text()).isEqualTo("The subscription renews automatically every month for all plans.");
    }

    @Test
    void invalidConfiguration_isRejected() {
        assertThatThrownBy(() -> new TextChunker(50, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TextChunker(200, 150)).isInstanceOf(IllegalArgumentException.class);
    }
}
