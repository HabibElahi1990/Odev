package com.example.demo.domain;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Principal {
    String tconst;
    int ordering;
    String nconst;
    String category;
    String job;
    String characters;

    public boolean isActor() {
        return "actor".equalsIgnoreCase(category) || "actress".equalsIgnoreCase(category);
    }
}
