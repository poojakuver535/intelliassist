package com.intelliassist.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryVectorStoreTest {

    private InMemoryVectorStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryVectorStore();
        store.addAll(List.of(
                new VectorEntry(1L, 10L, "Refunds", 1, "refund text", new float[]{1f, 0f, 0f}),
                new VectorEntry(2L, 10L, "Refunds", 2, "partly related", new float[]{0.7f, 0.7f, 0f}),
                new VectorEntry(3L, 20L, "Shipping", 1, "shipping text", new float[]{0f, 0f, 1f})));
    }

    @Test
    void search_returnsMostSimilarFirst_andRespectsTopK() {
        List<SearchResult> results = store.search(new float[]{1f, 0.1f, 0f}, 2, 0.0);
        assertThat(results).hasSize(2);
        assertThat(results.get(0).entry().chunkId()).isEqualTo(1L);
        assertThat(results.get(1).entry().chunkId()).isEqualTo(2L);
    }

    @Test
    void search_filtersByMinScore() {
        List<SearchResult> results = store.search(new float[]{1f, 0f, 0f}, 10, 0.9);
        assertThat(results).extracting(r -> r.entry().chunkId()).containsExactly(1L);
    }

    @Test
    void removeDocument_removesAllItsChunks() {
        store.removeDocument(10L);
        assertThat(store.size()).isEqualTo(1);
        assertThat(store.search(new float[]{1f, 0f, 0f}, 10, 0.5)).isEmpty();
    }
}
