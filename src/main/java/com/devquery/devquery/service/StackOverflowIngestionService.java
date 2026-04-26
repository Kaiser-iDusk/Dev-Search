package com.devquery.devquery.service;

import com.devquery.devquery.models.IngestedContent;
import com.devquery.devquery.repo.IngestedContentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Fetches questions and accepted/top answers from Stack Overflow
 * using the Stack Exchange API v2.3.
 *
 * API docs: https://api.stackexchange.com/docs
 * No auth required, but an API key gives higher rate limits (10k/day vs 300/day).
 */
@Slf4j
@Service
public class StackOverflowIngestionService {

    private final RestClient restClient;
    private final IngestedContentRepository repository;

    @Value("${devquery.stackexchange.api-url}")
    private String apiUrl;

    @Value("${devquery.stackexchange.site}")
    private String site;

    @Value("${devquery.stackexchange.tags}")
    private String tags;

    @Value("${devquery.stackexchange.page-size}")
    private int pageSize;

    @Value("${devquery.stackexchange.max-pages}")
    private int maxPages;

    @Value("${devquery.stackexchange.api-key:}")
    private String apiKey;

    public StackOverflowIngestionService(RestClient.Builder restClientBuilder,
                                         IngestedContentRepository repository) {
        this.restClient = restClientBuilder.build();
        this.repository = repository;
    }

    /**
     * Fetches top-voted questions with answers for the configured tags.
     * Returns the number of new questions ingested.
     */
    public int ingestQuestions() {
        log.info("Starting Stack Overflow ingestion for tags: {}", tags);
        int totalIngested = 0;

        for (int page = 1; page <= maxPages; page++) {
            List<IngestedContent> batch = fetchPage(page);
            if (batch.isEmpty()) {
                log.info("No more results at page {}, stopping.", page);
                break;
            }

            // Filter out already-ingested content
            List<IngestedContent> newContent = batch.stream()
                    .filter(c -> !repository.existsByExternalId(c.getExternalId()))
                    .collect(Collectors.toList());

            if (!newContent.isEmpty()) {
                repository.saveAll(newContent);
                totalIngested += newContent.size();
                log.info("Page {}: ingested {} new questions (skipped {} duplicates)",
                        page, newContent.size(), batch.size() - newContent.size());
            }
        }

        log.info("Stack Overflow ingestion complete. Total new questions: {}", totalIngested);
        return totalIngested;
    }

    private List<IngestedContent> fetchPage(int page) {
        try {
            UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(apiUrl + "/search/advanced")
                    .queryParam("order", "desc")
                    .queryParam("sort", "votes")
                    .queryParam("tagged", tags)
                    .queryParam("answers", 1)        // only questions with answers
                    .queryParam("filter", "withbody") // include body text
                    .queryParam("site", site)
                    .queryParam("page", page)
                    .queryParam("pagesize", pageSize);

            if (apiKey != null && !apiKey.isBlank()) {
                uriBuilder.queryParam("key", apiKey);
            }

            String uri = uriBuilder.toUriString();

            JsonNode response = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.has("items")) {
                return List.of();
            }

            JsonNode items = response.get("items");
            List<IngestedContent> results = new ArrayList<>();

            for (JsonNode item : items) {
                String questionId = item.get("question_id").asText();
                String title = item.get("title").asText();
                String body = stripHtml(item.path("body").asText(""));
                String link = item.get("link").asText();
                int score = item.get("score").asInt(0);

                // Collect tags
                String questionTags = StreamSupport.stream(item.path("tags").spliterator(), false)
                        .map(JsonNode::asText)
                        .collect(Collectors.joining(","));

                long creationDate = item.get("creation_date").asLong();

                // Now fetch the top answer for this question
                String topAnswer = fetchTopAnswer(questionId);
                String fullBody = "QUESTION:\n" + body + "\n\nBEST ANSWER:\n" + topAnswer;

                IngestedContent content = IngestedContent.builder()
                        .sourceType("STACKOVERFLOW")
                        .externalId("so-" + questionId)
                        .title(title)
                        .body(fullBody)
                        .sourceUrl(link)
                        .tags(questionTags)
                        .score(score)
                        .createdAt(Instant.ofEpochSecond(creationDate))
                        .embedded(false)
                        .build();

                results.add(content);
            }

            return results;

        } catch (Exception e) {
            log.error("Error fetching SO page {}: {}", page, e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Fetches the top-scoring answer for a given question.
     */
    private String fetchTopAnswer(String questionId) {
        try {
            UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(apiUrl + "/questions/" + questionId + "/answers")
                    .queryParam("order", "desc")
                    .queryParam("sort", "votes")
                    .queryParam("filter", "withbody")
                    .queryParam("site", site)
                    .queryParam("pagesize", 1);

            if (apiKey != null && !apiKey.isBlank()) {
                uriBuilder.queryParam("key", apiKey);
            }

            JsonNode response = restClient.get()
                    .uri(uriBuilder.toUriString())
                    .retrieve()
                    .body(JsonNode.class);

            if (response != null && response.has("items") && !response.get("items").isEmpty()) {
                return stripHtml(response.get("items").get(0).path("body").asText(""));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch answer for question {}: {}", questionId, e.getMessage());
        }
        return "(no answer available)";
    }

    /**
     * Strips HTML tags and decodes entities using Jsoup.
     * SO API returns HTML-encoded bodies — Jsoup handles all edge cases cleanly.
     */
    private String stripHtml(String html) {
        if (html == null || html.isBlank()) return "";
        return Jsoup.parse(html).text();
    }
}