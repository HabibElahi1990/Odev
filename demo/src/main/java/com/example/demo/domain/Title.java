package com.example.demo.domain;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Title {
    String tconst;
    String titleType;
    String primaryTitle;
    String originalTitle;
    boolean adult;
    Integer startYear;
    Integer endYear;
    Integer runtimeMinutes;
    String[] genres;
}
