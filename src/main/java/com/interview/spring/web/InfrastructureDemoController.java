package com.interview.spring.web;

import com.interview.spring.aop.LoggingAspect;
import com.interview.spring.async.ScheduledJobs;
import com.interview.spring.async.service.ReportService;
import com.interview.spring.cache.service.SlowMathService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cache.CacheManager;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Public hands-on endpoints: caching, @Async, @Scheduled, AOP statistics and the RestClient HTTP client.
 */
@RestController
@RequestMapping("/api/demo")
@Tag(name = "05 Caching, Async, Scheduling, AOP, RestClient demos (public)")
public class InfrastructureDemoController {

    private final SlowMathService slowMath;
    private final CacheManager cacheManager;
    private final ReportService reports;
    private final ScheduledJobs scheduledJobs;
    private final LoggingAspect loggingAspect;
    private final RestClient.Builder restClientBuilder;
    private final Environment environment;

    public InfrastructureDemoController(SlowMathService slowMath, CacheManager cacheManager, ReportService reports,
                                        ScheduledJobs scheduledJobs, LoggingAspect loggingAspect,
                                        RestClient.Builder restClientBuilder, Environment environment) {
        this.slowMath = slowMath;
        this.cacheManager = cacheManager;
        this.reports = reports;
        this.scheduledJobs = scheduledJobs;
        this.loggingAspect = loggingAspect;
        this.restClientBuilder = restClientBuilder;
        this.environment = environment;
    }

    @Operation(summary = "@Cacheable: first call ~1000 ms, repeated call ~0 ms")
    @GetMapping("/cache/square/{n}")
    public Map<String, Object> square(@PathVariable("n") long n) {
        long start = System.currentTimeMillis();
        long result = slowMath.slowSquare(n);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("n", n);
        body.put("square", result);
        body.put("tookMillis", System.currentTimeMillis() - start);
        body.put("cacheManager", cacheManager.getClass().getSimpleName());
        body.put("caches", cacheManager.getCacheNames());
        return body;
    }

    @Operation(summary = "@CacheEvict(allEntries = true): clear the squares cache")
    @DeleteMapping("/cache/squares")
    public Map<String, String> clearCache() {
        slowMath.clear();
        return Map.of("squares", "cache cleared");
    }

    @Operation(summary = "@Async: 3 reports of 500 ms each run in parallel (~500 ms total, not 1500)")
    @GetMapping("/async/reports")
    public Map<String, Object> asyncReports() {
        long start = System.currentTimeMillis();
        CompletableFuture<String> a = reports.generate("Sales");
        CompletableFuture<String> b = reports.generate("HR");
        CompletableFuture<String> c = reports.generate("Finance");
        CompletableFuture.allOf(a, b, c).join();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("results", List.of(a.join(), b.join(), c.join()));
        body.put("callerThread", Thread.currentThread().getName());
        body.put("totalMillis", System.currentTimeMillis() - start);
        return body;
    }

    @Operation(summary = "@Scheduled: heartbeat job runs every 10 seconds")
    @GetMapping("/scheduling")
    public Map<String, Object> scheduling() {
        return Map.of("heartbeatRuns", scheduledJobs.heartbeatCount(), "lastRun", scheduledJobs.lastRun());
    }

    @Operation(summary = "AOP: calls counted by @Before, timings from @Around, errors from @AfterThrowing")
    @GetMapping("/aop/stats")
    public Map<String, Object> aopStats() {
        return loggingAspect.stats();
    }

    @Operation(summary = "RestClient (Spring 6.1): this app calls its own /api/core/greet over HTTP")
    @GetMapping("/client/self-call")
    public Map<String, Object> selfCall() {
        String port = environment.getProperty("local.server.port", "8080");
        RestClient client = restClientBuilder.baseUrl("http://localhost:" + port).build();
        Map<String, Object> response = client.get()
                .uri(uriBuilder -> uriBuilder.path("/api/core/greet")
                        .queryParam("name", "RestClient")
                        .queryParam("lang", "hi")
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {
                });
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("calledUrl", "http://localhost:" + port + "/api/core/greet?name=RestClient&lang=hi");
        body.put("response", response);
        body.put("note", "RestClient replaces RestTemplate for new code; WebClient for reactive; "
                + "@HttpExchange interfaces for declarative clients");
        return body;
    }
}
