package com.devquery.devquery.models;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

/**
 * Stores raw content ingested from Stack Overflow and GitHub Issues.
 * This is your "source of truth" — vector embeddings reference back to this.
 */
@Entity
@Table(name = "ingested_content", indexes = {
        @Index(name = "idx_source_type", columnList = "sourceType"),
        @Index(name = "idx_external_id", columnList = "externalId", unique = true),
        @Index(name = "idx_ingested_at", columnList = "ingestedAt")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IngestedContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** "STACKOVERFLOW" or "GITHUB_ISSUE" */
    @Column(nullable = false)
    private String sourceType;

    /** Unique ID from the source (e.g., SO question ID, GitHub issue URL) */
    @Column(nullable = false, unique = true)
    private String externalId;

    /** Title of the question or issue */
    @Column(nullable = false, length = 1000)
    private String title;

    /** Full body text (question + top answers, or issue + comments) */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    /** URL back to the original source */
    @Column(nullable = false, length = 2000)
    private String sourceUrl;

    /** Comma-separated tags (e.g., "spring-boot,jpa,hibernate") */
    @Column(length = 500)
    private String tags;

    /** Score/upvotes from the source */
    private int score;

    /** When the content was originally created on the source */
    private Instant createdAt;

    /** When we ingested it */
    @Column(nullable = false)
    private Instant ingestedAt;

    /** Whether this content has been chunked and embedded */
    @Column(nullable = false)
    private boolean embedded;

    @PrePersist
    protected void onCreate() {
        if (ingestedAt == null) {
            ingestedAt = Instant.now();
        }
    }
}