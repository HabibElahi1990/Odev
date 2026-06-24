package com.example.demo.domain;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Rating {
    String tconst;
    double averageRating;
    int numVotes;
}
