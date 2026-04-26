package com.devquery.devquery.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SearchRequest {

    @NotBlank(message = "Query must not be blank")
    private String query;

    /** Number of context chunks to retrieve (default: 5) */
    @Builder.Default
    private int topK = 5;

    /** Optional: filter by tags (comma-separated) */
    private String filterTags;
}