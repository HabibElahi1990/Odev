package com.example.demo.service;

import com.example.demo.dto.RequestCountResponse;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RequestCounterService {

    private final AtomicLong requestCount = new AtomicLong();
    private final Instant startedAt = Instant.now();

    public void increment() {
        requestCount.incrementAndGet();
    }

    public RequestCountResponse getCount() {
        return RequestCountResponse.builder()
                .count(requestCount.get())
                .since(startedAt.toString())
                .build();
    }
}
