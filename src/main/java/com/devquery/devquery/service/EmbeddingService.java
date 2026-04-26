package com.devquery.devquery.service;

import com.devquery.devquery.models.IngestedContent;
import com.devquery.devquery.repo.IngestedContentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Takes raw ingested content, chunks it into smaller passages,
 * and stores the embeddings in PGVector via Spring AI's VectorStore.
 * Chunking Strategy:
 * - Fixed-size word chunks with overlap
 * - Hard character limit (6000 chars ≈ ~1500 tokens) to stay within
 *   nomic-embed-text's 8192 token context window
 * - Each chunk carries metadata (source URL, tags, score, title)
 */
@Slf4j
@Service
public class EmbeddingService {

    private final VectorStore vectorStore;
    private final IngestedContentRepository repository;

    /**
     * Hard character limit per chunk. nomic-embed-text has 8192 token limit.
     * ~4 chars per token means 6000 chars ≈ 1500 tokens — safe margin.
     */
    private static final int MAX_CHUNK_CHARS = 6000;

    @Value("${devquery.ingestion.chunk-size}")
    private int chunkSize;

    @Value("${devquery.ingestion.chunk-overlap}")
    private int chunkOverlap;

    public EmbeddingService(VectorStore vectorStore,
                            IngestedContentRepository repository) {
        this.vectorStore = vectorStore;
        this.repository = repository;
    }

    /**
     * Processes all un-embedded content: chunks it and stores vectors.
     * Returns the number of documents (chunks) embedded.
     */
    public int embedPendingContent() {
        List<IngestedContent> pending = repository.findByEmbeddedFalse();
        log.info("Found {} un-embedded documents to process", pending.size());

        if (pending.isEmpty()) return 0;

        int totalChunks = 0;
        int skippedChunks = 0;

        for (IngestedContent content : pending) {
            List<Document> chunks = chunkContent(content);

            for (Document chunk : chunks) {
                try {
                    vectorStore.add(List.of(chunk));
                    totalChunks++;

                    if (totalChunks % 50 == 0) {
                        log.info("Progress: embedded {} chunks so far", totalChunks);
                    }
                } catch (Exception e) {
                    skippedChunks++;
                    log.warn("Skipped chunk from '{}' (too large or error): {}",
                            content.getTitle(),
                            e.getMessage() != null ? e.getMessage().substring(0, Math.min(100, e.getMessage().length())) : "unknown");
                }
            }

            // Mark as embedded regardless — we don't want to retry failed ones forever
            content.setEmbedded(true);
            repository.save(content);
        }

        log.info("Embedding complete. Total chunks embedded: {}, skipped: {}", totalChunks, skippedChunks);
        return totalChunks;
    }

    /**
     * Splits a single IngestedContent into overlapping chunks.
     * Each chunk is hard-truncated to MAX_CHUNK_CHARS to prevent context length errors.
     */
    private List<Document> chunkContent(IngestedContent content) {
        String text = content.getTitle() + "\n\n" + content.getBody();
        String[] words = text.split("\\s+");

        List<Document> chunks = new ArrayList<>();
        int step = Math.max(1, chunkSize - chunkOverlap);

        for (int i = 0; i < words.length; i += step) {
            int end = Math.min(i + chunkSize, words.length);
            String chunkText = String.join(" ", Arrays.copyOfRange(words, i, end));

            // Hard truncate to stay within embedding model's context window
            if (chunkText.length() > MAX_CHUNK_CHARS) {
                chunkText = chunkText.substring(0, MAX_CHUNK_CHARS);
            }

            // Skip empty or very short chunks
            if (chunkText.length() < 20) continue;

            // Rich metadata for filtering and citation
            Document doc = getDocument(content, chunks, chunkText);
            chunks.add(doc);

            if (end >= words.length) break;
        }

        return chunks;
    }

    private static Document getDocument(IngestedContent content, List<Document> chunks, String chunkText) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source_type", content.getSourceType());
        metadata.put("source_url", content.getSourceUrl());
        metadata.put("title", content.getTitle());
        metadata.put("tags", content.getTags() != null ? content.getTags() : "");
        metadata.put("score", content.getScore());
        metadata.put("external_id", content.getExternalId());
        metadata.put("chunk_index", chunks.size());

        return new Document(chunkText, metadata);
    }
}