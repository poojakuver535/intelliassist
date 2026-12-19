package com.intelliassist.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.intelliassist.ai.EmbeddingTaskType;
import com.intelliassist.ai.GeminiClient;
import com.intelliassist.ai.PdfTextExtractor;
import com.intelliassist.ai.TextChunk;
import com.intelliassist.ai.TextChunker;
import com.intelliassist.ai.VectorEntry;
import com.intelliassist.ai.VectorStore;
import com.intelliassist.dto.DocumentResponse;
import com.intelliassist.entity.DocumentChunk;
import com.intelliassist.entity.KnowledgeDocument;
import com.intelliassist.entity.User;
import com.intelliassist.exception.AiServiceException;
import com.intelliassist.exception.BadRequestException;
import com.intelliassist.exception.ResourceNotFoundException;
import com.intelliassist.repository.DocumentChunkRepository;
import com.intelliassist.repository.KnowledgeDocumentRepository;
import com.intelliassist.repository.UserRepository;
import com.intelliassist.util.VectorUtils;

/**
 * Knowledge-base ingestion pipeline (the "indexing" half of RAG):
 *   PDF bytes -> text per page (PDFBox) -> overlapping chunks -> Gemini embeddings
 *   -> saved in MySQL (document_chunks) -> added to the in-memory vector store.
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);
    private static final int MAX_CHUNKS = 2000;

    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final UserRepository userRepository;
    private final PdfTextExtractor pdfTextExtractor;
    private final TextChunker textChunker;
    private final GeminiClient geminiClient;
    private final VectorStore vectorStore;

    public DocumentService(KnowledgeDocumentRepository documentRepository, DocumentChunkRepository chunkRepository,
                           UserRepository userRepository, PdfTextExtractor pdfTextExtractor, TextChunker textChunker,
                           GeminiClient geminiClient, VectorStore vectorStore) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.userRepository = userRepository;
        this.pdfTextExtractor = pdfTextExtractor;
        this.textChunker = textChunker;
        this.geminiClient = geminiClient;
        this.vectorStore = vectorStore;
    }

    public DocumentResponse upload(MultipartFile file, String title, Long adminId) {
        byte[] bytes = validatePdf(file);
        if (!geminiClient.isConfigured()) {
            throw new AiServiceException("AI is not configured: set GEMINI_API_KEY before uploading documents");
        }
        String fileName = file.getOriginalFilename() == null ? "document.pdf" : file.getOriginalFilename();
        String docTitle = (title == null || title.isBlank()) ? stripExtension(fileName) : title.trim();
        if (docTitle.length() > 200) {
            docTitle = docTitle.substring(0, 200);
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", adminId));
        KnowledgeDocument document = documentRepository.save(
                new KnowledgeDocument(docTitle, fileName, file.getSize(), admin));
        try {
            List<String> pages = pdfTextExtractor.extractPages(bytes);
            List<TextChunk> chunks = textChunker.chunk(pages);
            if (chunks.isEmpty()) {
                throw new BadRequestException("The PDF does not contain enough text to index");
            }
            if (chunks.size() > MAX_CHUNKS) {
                throw new BadRequestException("Document is too large (" + chunks.size() + " chunks, max " + MAX_CHUNKS + ")");
            }

            List<float[]> vectors = geminiClient.embedBatch(
                    chunks.stream().map(TextChunk::text).toList(), EmbeddingTaskType.RETRIEVAL_DOCUMENT, docTitle);

            List<DocumentChunk> entities = new ArrayList<>(chunks.size());
            for (int i = 0; i < chunks.size(); i++) {
                TextChunk c = chunks.get(i);
                entities.add(new DocumentChunk(document, i, c.pageNumber(), c.text(), VectorUtils.toBytes(vectors.get(i))));
            }
            List<DocumentChunk> saved = chunkRepository.saveAll(entities);

            document.markReady(pages.size(), saved.size());
            documentRepository.save(document);

            List<VectorEntry> entries = new ArrayList<>(saved.size());
            for (int i = 0; i < saved.size(); i++) {
                DocumentChunk c = saved.get(i);
                entries.add(new VectorEntry(c.getId(), document.getId(), docTitle, c.getPageNumber(), c.getContent(),
                        vectors.get(i)));
            }
            vectorStore.addAll(entries);
            log.info("Indexed document '{}' ({} pages, {} chunks)", docTitle, pages.size(), saved.size());
            return DocumentResponse.from(document);
        } catch (RuntimeException e) {
            log.warn("Failed to index document '{}': {}", docTitle, e.getMessage());
            chunkRepository.deleteByDocumentId(document.getId());
            document.markFailed(e.getMessage());
            documentRepository.save(document);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list() {
        return documentRepository.findAllByOrderByCreatedAtDesc().stream().map(DocumentResponse::from).toList();
    }

    @Transactional
    public void delete(Long documentId) {
        KnowledgeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Document", documentId));
        chunkRepository.deleteByDocumentId(documentId);
        documentRepository.delete(document);
        vectorStore.removeDocument(documentId);
        log.info("Deleted document {} and its chunks", documentId);
    }

    // ------------------------------------------------------------------ helpers

    private byte[] validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please choose a PDF file to upload");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".pdf")) {
            throw new BadRequestException("Only PDF files are supported");
        }
        try {
            byte[] bytes = file.getBytes();
            // Every real PDF starts with "%PDF" – don't trust the file extension alone.
            if (bytes.length < 4 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F') {
                throw new BadRequestException("The file is not a valid PDF");
            }
            return bytes;
        } catch (IOException e) {
            throw new BadRequestException("Could not read the uploaded file");
        }
    }

    private static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
