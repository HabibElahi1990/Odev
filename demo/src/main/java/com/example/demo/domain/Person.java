package com.example.demo.domain;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Person {
    String nconst;
    String primaryName;
    Integer birthYear;
    Integer deathYear;
    String[] primaryProfession;
    String[] knownForTitles;

    public boolean isAlive() {
        return deathYear == null;
    }
}
