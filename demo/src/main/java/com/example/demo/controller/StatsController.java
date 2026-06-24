package com.example.demo.controller;

import com.example.demo.dto.RequestCountResponse;
import com.example.demo.service.RequestCounterService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final RequestCounterService requestCounterService;

    @GetMapping("/requests")
    public RequestCountResponse requestCount() {
        return requestCounterService.getCount();
    }
}
