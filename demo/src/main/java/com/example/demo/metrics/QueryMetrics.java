package com.example.demo.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class QueryMetrics {

    private final MeterRegistry meterRegistry;

    public <T> T record(String queryName, Supplier<T> supplier) {
        Timer timer = Timer.builder("imdb.query")
                .tag("query", queryName)
                .register(meterRegistry);
        return timer.record(supplier);
    }
}
