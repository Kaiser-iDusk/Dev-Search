package com.devquery.devquery.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SourceDocument {

    private String title;
    private String sourceUrl;
    private String sourceType;
    private String tags;
    private int score;
    private String snippet;
}