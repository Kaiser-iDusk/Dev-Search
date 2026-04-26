package com.devquery.devquery.dto;

import lombok.*;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SearchResponse {

    private String query;
    private String answer;
    private List<SourceDocument> sources;
}