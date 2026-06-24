package com.example.demo.domain;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Crew {
    String tconst;
    String[] directors;
    String[] writers;
}
