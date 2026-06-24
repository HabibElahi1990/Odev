package com.example.demo.dto;

import com.example.demo.domain.Person;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PersonResponse {
    String nconst;
    String primaryName;
    Integer birthYear;
    Integer deathYear;
    String[] primaryProfession;

    public static PersonResponse fromPerson(Person person) {
        return PersonResponse.builder()
                .nconst(person.getNconst())
                .primaryName(person.getPrimaryName())
                .birthYear(person.getBirthYear())
                .deathYear(person.getDeathYear())
                .primaryProfession(person.getPrimaryProfession())
                .build();
    }
}
