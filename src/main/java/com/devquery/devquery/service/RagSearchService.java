package com.devquery.devquery.service;

import com.devquery.devquery.dto.SearchRequest;
import com.devquery.devquery.dto.SearchResponse;
import com.devquery.devquery.dto.SourceDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The core RAG (Retrieval-Augmented Generation) service.
 *
 * Flow:
 * 1. User sends a natural language query
 * 2. Query is embedded and used to search PGVector for relevant chunks
 * 3. Top-k chunks are stuffed into a prompt as context
 * 4. LLM generates a grounded answer with citations
 */
@Slf4j
@Service
public class RagSearchService {

    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT = """
            You are DevQuery, an expert developer assistant. Your job is to answer
            programming questions accurately using ONLY the provided context from
            Stack Overflow answers and GitHub issues.

            Rules:
            1. Base your answer ONLY on the provided context. If the context doesn't
               contain enough info, say so honestly.
            2. Cite your sources by referencing the source URL in brackets like [Source: URL].
            3. Include code examples when relevant.
            4. If multiple sources give conflicting answers, present both and explain
               which is more likely correct and why.
            5. Be concise but thorough. Developers value precision.
            """;

    private static final String USER_PROMPT_TEMPLATE = """
            Context from developer knowledge base:
            ---
            %s
            ---

            Question: %s

            Please provide a detailed, well-cited answer.
            """;

    public RagSearchService(VectorStore vectorStore, ChatClient.Builder chatClientBuilder) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

    /**
     * Performs a RAG search: retrieves relevant docs, generates an answer.
     */
    public SearchResponse search(SearchRequest request) {
        log.info("Processing search query: {}", request.getQuery());

        // Step 1: Retrieve relevant chunks from vector store
        List<Document> relevantDocs = retrieveDocuments(request.getQuery(), request.getTopK());
        log.info("Retrieved {} relevant document chunks", relevantDocs.size());

        if (relevantDocs.isEmpty()) {
            return SearchResponse.builder()
                    .query(request.getQuery())
                    .answer("I couldn't find any relevant information in the knowledge base for your question. " +
                            "Try rephrasing or ensure the topic has been ingested.")
                    .sources(List.of())
                    .build();
        }

        // Step 2: Build context from retrieved documents
        String context = buildContext(relevantDocs);

        // Step 3: Generate answer using LLM
        String answer = chatClient.prompt()
                .user(String.format(USER_PROMPT_TEMPLATE, context, request.getQuery()))
                .call()
                .content();

        // Step 4: Extract source info for the response
        List<SourceDocument> sources = extractSources(relevantDocs);

        return SearchResponse.builder()
                .query(request.getQuery())
                .answer(answer)
                .sources(sources)
                .build();
    }

    /**
     * Streaming variant - returns the answer token-by-token as a Flux.
     * Great for real-time UX in the frontend.
     */
    public Flux<String> searchStream(SearchRequest request) {
        List<Document> relevantDocs = retrieveDocuments(request.getQuery(), request.getTopK());

        if (relevantDocs.isEmpty()) {
            return Flux.just("No relevant documents found for your query.");
        }

        String context = buildContext(relevantDocs);

        return chatClient.prompt()
                .user(String.format(USER_PROMPT_TEMPLATE, context, request.getQuery()))
                .stream()
                .content();
    }

    private List<Document> retrieveDocuments(String query, int topK) {
        return vectorStore.similaritySearch(
                org.springframework.ai.vectorstore.SearchRequest.builder()
                        .query(query)
                        .topK(topK > 0 ? topK : 5)
                        .build()
        );
    }

    private String buildContext(List<Document> docs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < docs.size(); i++) {
            Document doc = docs.get(i);
            sb.append(String.format("[Source %d: %s]\n", i + 1,
                    doc.getMetadata().getOrDefault("source_url", "unknown")));
            sb.append(String.format("Title: %s\n",
                    doc.getMetadata().getOrDefault("title", "untitled")));
            sb.append(String.format("Tags: %s\n",
                    doc.getMetadata().getOrDefault("tags", "")));
            sb.append(doc.getText());
            sb.append("\n\n---\n\n");
        }
        return sb.toString();
    }

    private List<SourceDocument> extractSources(List<Document> docs) {
        return docs.stream()
                .map(doc -> {
                    assert doc.getText() != null;
                    return SourceDocument.builder()
                            .title((String) doc.getMetadata().getOrDefault("title", ""))
                            .sourceUrl((String) doc.getMetadata().getOrDefault("source_url", ""))
                            .sourceType((String) doc.getMetadata().getOrDefault("source_type", ""))
                            .tags((String) doc.getMetadata().getOrDefault("tags", ""))
                            .score((Integer) doc.getMetadata().getOrDefault("score", 0))
                            .snippet(doc.getText().substring(0, Math.min(200, doc.getText().length())) + "...")
                            .build();
                })
                .collect(Collectors.toList());
    }
}