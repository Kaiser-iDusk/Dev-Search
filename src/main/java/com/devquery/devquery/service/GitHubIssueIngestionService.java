package com.devquery.devquery.service;

import com.devquery.devquery.models.IngestedContent;
import com.devquery.devquery.repo.IngestedContentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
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
 * Fetches issues and their comments from GitHub repositories.
 *
 * Uses the GitHub REST API v3.
 * Without a token: 60 requests/hour.
 * With a personal access token: 5,000 requests/hour.
 */
@Slf4j
@Service
public class GitHubIssueIngestionService {

    private final RestClient restClient;
    private final IngestedContentRepository repository;

    @Value("${devquery.github.api-url}")
    private String apiUrl;

    @Value("${devquery.github.repos}")
    private String repos;

    @Value("${devquery.github.per-page}")
    private int perPage;

    @Value("${devquery.github.max-pages}")
    private int maxPages;

    @Value("${devquery.github.token:}")
    private String token;

    public GitHubIssueIngestionService(RestClient.Builder restClientBuilder,
                                       IngestedContentRepository repository) {
        this.restClient = restClientBuilder.build();
        this.repository = repository;
    }

    /**
     * Ingests issues from all configured repos.
     * Returns the total number of new issues ingested.
     */
    public int ingestIssues() {
        String[] repoList = repos.split(",");
        int totalIngested = 0;

        for (String repo : repoList) {
            repo = repo.trim();
            log.info("Starting GitHub issue ingestion for repo: {}", repo);
            totalIngested += ingestRepoIssues(repo);
        }

        log.info("GitHub ingestion complete. Total new issues: {}", totalIngested);
        return totalIngested;
    }

    private int ingestRepoIssues(String repo) {
        int ingested = 0;

        for (int page = 1; page <= maxPages; page++) {
            List<IngestedContent> batch = fetchIssuePage(repo, page);
            if (batch.isEmpty()) break;

            List<IngestedContent> newContent = batch.stream()
                    .filter(c -> !repository.existsByExternalId(c.getExternalId()))
                    .collect(Collectors.toList());

            if (!newContent.isEmpty()) {
                repository.saveAll(newContent);
                ingested += newContent.size();
                log.info("{} page {}: ingested {} new issues", repo, page, newContent.size());
            }
        }

        return ingested;
    }

    private List<IngestedContent> fetchIssuePage(String repo, int page) {
        try {
            String uri = UriComponentsBuilder.fromUriString(apiUrl + "/repos/" + repo + "/issues")
                    .queryParam("state", "closed")        // closed issues have resolutions
                    .queryParam("sort", "comments")        // most-discussed first
                    .queryParam("direction", "desc")
                    .queryParam("per_page", perPage)
                    .queryParam("page", page)
                    .toUriString();

            RestClient.RequestHeadersSpec<?> request = restClient.get().uri(uri);

            // Add auth token if available
            if (token != null && !token.isBlank()) {
                request = request.header("Authorization", "Bearer " + token);
            }

            JsonNode items = request
                    .header("Accept", "application/vnd.github.v3+json")
                    .retrieve()
                    .body(JsonNode.class);

            if (items == null || !items.isArray()) return List.of();

            List<IngestedContent> results = new ArrayList<>();

            for (JsonNode item : items) {
                // Skip pull requests (GitHub API returns PRs as issues too)
                if (item.has("pull_request")) continue;

                String issueNumber = item.get("number").asText();
                String title = item.get("title").asText();
                String body = item.path("body").asText("");
                String htmlUrl = item.get("html_url").asText();
                String createdAtStr = item.get("created_at").asText();

                // Collect labels as tags
                String labelTags = StreamSupport.stream(item.path("labels").spliterator(), false)
                        .map(label -> label.get("name").asText())
                        .collect(Collectors.joining(","));

                int comments = item.get("comments").asInt(0);

                // Fetch top comments for issues with discussion
                String commentsText = "";
                if (comments > 0) {
                    commentsText = fetchTopComments(repo, issueNumber);
                }

                String fullBody = "ISSUE:\n" + body;
                if (!commentsText.isBlank()) {
                    fullBody += "\n\nDISCUSSION:\n" + commentsText;
                }

                IngestedContent content = IngestedContent.builder()
                        .sourceType("GITHUB_ISSUE")
                        .externalId("gh-" + repo.replace("/", "-") + "-" + issueNumber)
                        .title("[" + repo + "] " + title)
                        .body(fullBody)
                        .sourceUrl(htmlUrl)
                        .tags(labelTags)
                        .score(comments) // use comment count as quality signal
                        .createdAt(Instant.parse(createdAtStr))
                        .embedded(false)
                        .build();

                results.add(content);
            }

            return results;

        } catch (Exception e) {
            log.error("Error fetching GitHub issues for {} page {}: {}", repo, page, e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Fetches the first few comments on an issue (sorted by creation date).
     * We grab up to 5 comments to keep chunk sizes manageable.
     */
    private String fetchTopComments(String repo, String issueNumber) {
        try {
            String uri = UriComponentsBuilder.fromUriString(apiUrl + "/repos/" + repo + "/issues/" + issueNumber + "/comments")
                    .queryParam("per_page", 5)
                    .toUriString();

            RestClient.RequestHeadersSpec<?> request = restClient.get().uri(uri);

            if (token != null && !token.isBlank()) {
                request = request.header("Authorization", "Bearer " + token);
            }

            JsonNode comments = request
                    .header("Accept", "application/vnd.github.v3+json")
                    .retrieve()
                    .body(JsonNode.class);

            if (comments == null || !comments.isArray()) return "";

            return StreamSupport.stream(comments.spliterator(), false)
                    .map(c -> c.path("body").asText(""))
                    .filter(s -> !s.isBlank())
                    .collect(Collectors.joining("\n---\n"));

        } catch (Exception e) {
            log.warn("Failed to fetch comments for {}/issues/{}: {}", repo, issueNumber, e.getMessage());
            return "";
        }
    }
}