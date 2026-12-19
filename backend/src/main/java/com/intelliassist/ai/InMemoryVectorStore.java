package com.intelliassist.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.intelliassist.util.VectorUtils;

/**
 * Exact (brute-force) nearest-neighbour search over all chunk vectors held in memory.
 *
 * For a support knowledge base of a few thousand chunks this takes a few milliseconds and is 100% accurate.
 * Vectors are persisted in MySQL (document_chunks.embedding) and re-loaded at startup by VectorStoreLoader.
 * For millions of vectors you would move to an approximate index (HNSW) in a dedicated vector database.
 *
 * Thread-safe: ConcurrentHashMap keyed by documentId, each value an immutable list.
 */
@Component
public class InMemoryVectorStore implements VectorStore {

    private final Map<Long, List<VectorEntry>> byDocument = new ConcurrentHashMap<>();

    @Override
    public void addAll(List<VectorEntry> entries) {
        Map<Long, List<VectorEntry>> grouped = new java.util.HashMap<>();
        for (VectorEntry e : entries) {
            grouped.computeIfAbsent(e.documentId(), k -> new ArrayList<>()).add(e);
        }
        grouped.forEach((docId, list) -> byDocument.merge(docId, List.copyOf(list), (oldList, newList) -> {
            List<VectorEntry> merged = new ArrayList<>(oldList);
            merged.addAll(newList);
            return List.copyOf(merged);
        }));
    }

    @Override
    public void removeDocument(Long documentId) {
        byDocument.remove(documentId);
    }

    @Override
    public List<SearchResult> search(float[] queryVector, int topK, double minScore) {
        List<SearchResult> hits = new ArrayList<>();
        for (List<VectorEntry> entries : byDocument.values()) {
            for (VectorEntry e : entries) {
                if (e.vector().length != queryVector.length) {
                    continue; // vector created with a different embedding dimension
                }
                double score = VectorUtils.cosineSimilarity(queryVector, e.vector());
                if (score >= minScore) {
                    hits.add(new SearchResult(e, score));
                }
            }
        }
        hits.sort(Comparator.comparingDouble(SearchResult::score).reversed());
        return hits.size() > topK ? List.copyOf(hits.subList(0, topK)) : hits;
    }

    @Override
    public int size() {
        return byDocument.values().stream().mapToInt(List::size).sum();
    }

    @Override
    public void clear() {
        byDocument.clear();
    }
}
