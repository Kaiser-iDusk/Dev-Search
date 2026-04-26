package com.devquery.devquery.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IngestionStats {

    private long totalDocuments;
    private long stackOverflowDocs;
    private long githubIssueDocs;
    private long embeddedDocs;
    private String status;
}