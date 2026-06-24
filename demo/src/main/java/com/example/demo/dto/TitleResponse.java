package com.example.demo.dto;

import com.example.demo.domain.Person;
import com.example.demo.domain.Rating;
import com.example.demo.domain.Title;
import lombok.Builder;
import lombok.Value;

@Value
@Builder(toBuilder = true)
public class TitleResponse {
    String tconst;
    String titleType;
    String primaryTitle;
    String originalTitle;
    Integer startYear;
    Integer endYear;
    Integer runtimeMinutes;
    String[] genres;
    Double averageRating;
    Integer numVotes;
    String personId;
    String personName;

    public static TitleResponse fromTitle(Title title) {
        return TitleResponse.builder()
                .tconst(title.getTconst())
                .titleType(title.getTitleType())
                .primaryTitle(title.getPrimaryTitle())
                .originalTitle(title.getOriginalTitle())
                .startYear(title.getStartYear())
                .endYear(title.getEndYear())
                .runtimeMinutes(title.getRuntimeMinutes())
                .genres(title.getGenres())
                .build();
    }

    public static TitleResponse fromTitleWithPerson(Title title, Person person) {
        return fromTitle(title).toBuilder()
                .personId(person.getNconst())
                .personName(person.getPrimaryName())
                .build();
    }

    public static TitleResponse fromTitleWithRating(Title title, Rating rating) {
        return fromTitle(title).toBuilder()
                .averageRating(rating.getAverageRating())
                .numVotes(rating.getNumVotes())
                .build();
    }
}
