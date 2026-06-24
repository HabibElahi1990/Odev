package com.example.demo.controller;

import com.example.demo.dto.BestTitleByYearResponse;
import com.example.demo.dto.PageResponse;
import com.example.demo.dto.TitleResponse;
import com.example.demo.service.TitleQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/titles")
@Validated
@RequiredArgsConstructor
public class TitleController {

    private final TitleQueryService titleQueryService;

    @GetMapping("/director-writer-alive")
    public PageResponse<TitleResponse> directorWriterAlive(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return titleQueryService.findDirectorWriterAliveTitles(page, size);
    }

    @GetMapping("/shared-actors")
    public PageResponse<TitleResponse> sharedActors(
            @RequestParam @NotBlank String actor1,
            @RequestParam @NotBlank String actor2,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return titleQueryService.findSharedActorTitles(actor1, actor2, page, size);
    }

    @GetMapping("/best-by-genre")
    public PageResponse<BestTitleByYearResponse> bestByGenre(
            @RequestParam @NotBlank String genre,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return titleQueryService.findBestTitlesByGenrePerYear(genre, page, size);
    }
}
