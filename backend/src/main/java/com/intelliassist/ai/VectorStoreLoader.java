package com.intelliassist.ai;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.intelliassist.entity.DocumentStatus;
import com.intelliassist.repository.DocumentChunkRepository;
import com.intelliassist.util.VectorUtils;

/** On startup, loads every stored chunk vector from MySQL into the in-memory vector store. */
@Component
public class VectorStoreLoader {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreLoader.class);

    private final DocumentChunkRepository chunkRepository;
    private final VectorStore vectorStore;

    public VectorStoreLoader(DocumentChunkRepository chunkRepository, VectorStore vectorStore) {
        this.chunkRepository = chunkRepository;
        this.vectorStore = vectorStore;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void loadVectors() {
        vectorStore.clear();
        List<VectorEntry> entries = chunkRepository.findAllWithDocumentByStatus(DocumentStatus.READY).stream()
                .map(c -> new VectorEntry(c.getId(), c.getDocument().getId(), c.getDocument().getTitle(),
                        c.getPageNumber(), c.getContent(), VectorUtils.fromBytes(c.getEmbedding())))
                .toList();
        vectorStore.addAll(entries);
        log.info("Vector store ready: {} chunks loaded", entries.size());
    }
}
