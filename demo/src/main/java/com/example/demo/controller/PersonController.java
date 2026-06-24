package com.example.demo.controller;

import com.example.demo.dto.PersonResponse;
import com.example.demo.service.PersonLookupService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/people")
@Validated
@RequiredArgsConstructor
public class PersonController {

    private final PersonLookupService personLookupService;

    @GetMapping("/search")
    public List<PersonResponse> searchByName(
            @RequestParam @NotBlank String name,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit
    ) {
        return personLookupService.searchByName(name, limit);
    }
}
