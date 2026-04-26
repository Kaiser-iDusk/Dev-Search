package com.devquery.devquery.controller;

import com.devquery.devquery.dto.SearchRequest;
import com.devquery.devquery.dto.SearchResponse;
import com.devquery.devquery.service.RagSearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@CrossOrigin(origins = "*") // For local frontend dev; lock down in production
public class SearchController {

    private final RagSearchService ragSearchService;

    /**
     * Standard search - returns complete answer with sources.
     *
     * POST /api/search
     * { "query": "How do I handle circular dependencies in Spring Boot?" }
     */
    @PostMapping
    public SearchResponse search(@Valid @RequestBody SearchRequest request) {
        return ragSearchService.search(request);
    }

    /**
     * Streaming search - returns answer token-by-token via SSE.
     * Great for real-time UX.
     *
     * POST /api/search/stream
     * { "query": "How do I configure multiple datasources?" }
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> searchStream(@Valid @RequestBody SearchRequest request) {
        return ragSearchService.searchStream(request);
    }
}