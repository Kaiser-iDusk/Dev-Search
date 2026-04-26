package com.devquery.devquery.controller;

import com.devquery.devquery.dto.IngestionStats;
import com.devquery.devquery.repo.IngestedContentRepository;
import com.devquery.devquery.service.EmbeddingService;
import com.devquery.devquery.service.GitHubIssueIngestionService;
import com.devquery.devquery.service.StackOverflowIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final StackOverflowIngestionService soService;
    private final GitHubIssueIngestionService ghService;
    private final EmbeddingService embeddingService;
    private final IngestedContentRepository repository;

    /**
     * Trigger Stack Overflow ingestion manually.
     * POST /api/admin/ingest/stackoverflow
     */
    @PostMapping("/ingest/stackoverflow")
    public ResponseEntity<Map<String, Object>> ingestStackOverflow() {
        int count = soService.ingestQuestions();
        return ResponseEntity.ok(Map.of(
                "source", "stackoverflow",
                "newDocuments", count,
                "message", "Ingestion complete"
        ));
    }

    /**
     * Trigger GitHub issues ingestion manually.
     * POST /api/admin/ingest/github
     */
    @PostMapping("/ingest/github")
    public ResponseEntity<Map<String, Object>> ingestGitHub() {
        int count = ghService.ingestIssues();
        return ResponseEntity.ok(Map.of(
                "source", "github",
                "newDocuments", count,
                "message", "Ingestion complete"
        ));
    }

    /**
     * Trigger embedding for all un-embedded content.
     * POST /api/admin/embed
     */
    @PostMapping("/embed")
    public ResponseEntity<Map<String, Object>> embedContent() {
        int chunks = embeddingService.embedPendingContent();
        return ResponseEntity.ok(Map.of(
                "chunksEmbedded", chunks,
                "message", "Embedding complete"
        ));
    }

    /**
     * Run the full pipeline: ingest from all sources, then embed.
     * POST /api/admin/ingest/all
     */
    @PostMapping("/ingest/all")
    public ResponseEntity<Map<String, Object>> ingestAll() {
        int soCount = soService.ingestQuestions();
        int ghCount = ghService.ingestIssues();
        int chunks = embeddingService.embedPendingContent();

        return ResponseEntity.ok(Map.of(
                "stackOverflowDocs", soCount,
                "githubDocs", ghCount,
                "chunksEmbedded", chunks,
                "message", "Full pipeline complete"
        ));
    }

    /**
     * Get ingestion statistics.
     * GET /api/admin/stats
     */
    @GetMapping("/stats")
    public IngestionStats getStats() {
        return IngestionStats.builder()
                .totalDocuments(repository.count())
                .stackOverflowDocs(repository.countBySourceType("STACKOVERFLOW"))
                .githubIssueDocs(repository.countBySourceType("GITHUB_ISSUE"))
                .embeddedDocs(repository.countByEmbeddedTrue())
                .status("OK")
                .build();
    }
}