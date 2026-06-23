package com.rapidx.aggregator.controller;

import com.rapidx.aggregator.service.AsyncServiceAggregator;
import com.rapidx.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Controller demonstrating various Async REST patterns
 * Pattern: Microservices communicating through asynchronous APIs
 */
@RestController
@RequestMapping("/api/async")
@Tag(name = "Async Aggregator", description = "Demonstrates async REST patterns with WebClient and CompletableFuture")
public class AsyncAggregatorController {

    private static final Logger log = LoggerFactory.getLogger(AsyncAggregatorController.class);

    @Autowired
    private AsyncServiceAggregator asyncServiceAggregator;

    /**
     * Pattern 1: Simple async REST call using Reactor Mono
     * Non-blocking, returns immediately with a Mono that will be resolved asynchronously
     */
    @GetMapping("/audit")
    @Operation(summary = "Fetch audit logs asynchronously using WebClient (Mono pattern)")
    public Mono<ResponseEntity<ApiResponse<Map<String, Object>>>> fetchAuditLogsAsync() {
        log.info("Received request for async audit logs");

        return asyncServiceAggregator.fetchAuditLogsAsync()
                .map(data -> ResponseEntity.ok(
                        ApiResponse.success("Audit logs fetched asynchronously", data)
                ))
                .defaultIfEmpty(ResponseEntity.noContent().build());
    }

    /**
     * Pattern 2: Parallel async calls to multiple services using WebClient
     * Aggregates responses from multiple microservices concurrently
     */
    @GetMapping("/aggregate")
    @Operation(summary = "Aggregate data from multiple services in parallel (WebClient Mono.zip pattern)")
    public Mono<ResponseEntity<ApiResponse<Map<String, Object>>>> aggregateServicesAsync() {
        log.info("Received request for async aggregation using WebClient");

        return asyncServiceAggregator.aggregateServicesDataAsync()
                .map(data -> ResponseEntity.ok(
                        ApiResponse.success("Data aggregated from multiple services asynchronously", data)
                ))
                .onErrorResume(error -> {
                    log.error("Error in async aggregation: {}", error.getMessage());
                    return Mono.just(ResponseEntity.internalServerError()
                            .body(ApiResponse.error("Error aggregating services: " + error.getMessage())));
                });
    }

    /**
     * Pattern 3: CompletableFuture-based async pattern
     * Traditional Java async approach for comparison with reactive approach
     */
    @GetMapping("/aggregate-future")
    @Operation(summary = "Aggregate data using CompletableFuture pattern")
    public CompletableFuture<ResponseEntity<ApiResponse<Map<String, Object>>>> aggregateWithFuture() {
        log.info("Received request for async aggregation using CompletableFuture");

        return asyncServiceAggregator.aggregateWithCompletableFuture()
                .thenApply(data -> ResponseEntity.ok(
                        ApiResponse.success("Data aggregated using CompletableFuture", data)
                ))
                .exceptionally(error -> {
                    log.error("Error in CompletableFuture aggregation: {}", error.getMessage());
                    return ResponseEntity.internalServerError()
                            .body(ApiResponse.error("Error aggregating services: " + error.getMessage()));
                });
    }

    /**
     * Pattern 4: Async calls with fallback/resilience
     * Demonstrates graceful degradation - continues even if some services fail
     */
    @GetMapping("/aggregate-resilient")
    @Operation(summary = "Aggregate data with fallback for failed services (resilience pattern)")
    public Mono<ResponseEntity<ApiResponse<Map<String, Object>>>> aggregateWithFallback() {
        log.info("Received request for resilient async aggregation");

        return asyncServiceAggregator.aggregateWithFallback()
                .map(data -> ResponseEntity.ok(
                        ApiResponse.success("Data aggregated with resilience fallback", data)
                ));
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    @Operation(summary = "Health check for async aggregator")
    public Mono<ResponseEntity<ApiResponse<String>>> health() {
        return Mono.just(ResponseEntity.ok(
                ApiResponse.success("Async aggregator service is running")
        ));
    }
}
