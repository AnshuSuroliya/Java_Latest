package com.rapidx.aggregator.service;

import com.rapidx.common.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Service demonstrating Async REST patterns using WebClient and CompletableFuture
 * Pattern: Make parallel non-blocking calls to multiple microservices
 */
@Service
public class AsyncServiceAggregator {

    private static final Logger log = LoggerFactory.getLogger(AsyncServiceAggregator.class);

    private final WebClient authServiceWebClient;
    private final WebClient accountServiceWebClient;
    private final WebClient auditServiceWebClient;
    private final WebClient historyServiceWebClient;

    public AsyncServiceAggregator(
            @Qualifier("authServiceWebClient") WebClient authServiceWebClient,
            @Qualifier("accountServiceWebClient") WebClient accountServiceWebClient,
            @Qualifier("auditServiceWebClient") WebClient auditServiceWebClient,
            @Qualifier("historyServiceWebClient") WebClient historyServiceWebClient) {
        this.authServiceWebClient = authServiceWebClient;
        this.accountServiceWebClient = accountServiceWebClient;
        this.auditServiceWebClient = auditServiceWebClient;
        this.historyServiceWebClient = historyServiceWebClient;
    }

    /**
     * Pattern 1: Async REST with WebClient - Single service call
     * Returns a Mono for reactive non-blocking behavior
     */
    public Mono<Map<String, Object>> fetchAuditLogsAsync() {
        log.info("[ASYNC REST] Making async call to audit-service");

        return auditServiceWebClient
                .get()
                .uri("/api/audit")
                .retrieve()
                .bodyToMono(Object.class)
                .timeout(Duration.ofSeconds(5))
                .doOnSuccess(response -> log.info("[ASYNC REST] Successfully fetched audit logs"))
                .doOnError(error -> log.error("[ASYNC REST] Error fetching audit logs: {}", error.getMessage()))
                .map(auditData -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("service", "audit-service");
                    result.put("data", auditData);
                    return result;
                })
                .onErrorResume(error -> {
                    Map<String, Object> errorResult = new HashMap<>();
                    errorResult.put("service", "audit-service");
                    errorResult.put("error", error.getMessage());
                    return Mono.just(errorResult);
                });
    }

    /**
     * Pattern 2: Parallel Async REST calls using WebClient - Multiple services
     * Aggregates data from multiple microservices concurrently
     */
    public Mono<Map<String, Object>> aggregateServicesDataAsync() {
        log.info("[ASYNC REST] Starting parallel async calls to multiple services");

        Mono<Map<String, Object>> auditMono = fetchServiceData(auditServiceWebClient, "/api/audit", "audit-service");
        Mono<Map<String, Object>> historyMono = fetchServiceData(historyServiceWebClient, "/api/history", "history-service");

        // Combine both async calls - they execute in parallel
        return Mono.zip(auditMono, historyMono)
                .map(tuple -> {
                    Map<String, Object> aggregatedResult = new HashMap<>();
                    aggregatedResult.put("audit", tuple.getT1());
                    aggregatedResult.put("history", tuple.getT2());
                    aggregatedResult.put("aggregatedAt", System.currentTimeMillis());
                    log.info("[ASYNC REST] Successfully aggregated data from multiple services");
                    return aggregatedResult;
                })
                .doOnError(error -> log.error("[ASYNC REST] Error aggregating services: {}", error.getMessage()));
    }

    /**
     * Pattern 3: CompletableFuture-based async pattern
     * Traditional Java async approach for comparison
     */
    public CompletableFuture<Map<String, Object>> aggregateWithCompletableFuture() {
        log.info("[COMPLETABLE FUTURE] Starting async aggregation with CompletableFuture");

        CompletableFuture<Map<String, Object>> auditFuture = CompletableFuture.supplyAsync(() -> {
            try {
                log.info("[COMPLETABLE FUTURE] Fetching audit data...");
                Object auditData = auditServiceWebClient
                        .get()
                        .uri("/api/audit")
                        .retrieve()
                        .bodyToMono(Object.class)
                        .timeout(Duration.ofSeconds(5))
                        .block();

                Map<String, Object> result = new HashMap<>();
                result.put("service", "audit-service");
                result.put("data", auditData);
                return result;
            } catch (Exception e) {
                log.error("[COMPLETABLE FUTURE] Error fetching audit data: {}", e.getMessage());
                Map<String, Object> errorResult = new HashMap<>();
                errorResult.put("service", "audit-service");
                errorResult.put("error", e.getMessage());
                return errorResult;
            }
        });

        CompletableFuture<Map<String, Object>> historyFuture = CompletableFuture.supplyAsync(() -> {
            try {
                log.info("[COMPLETABLE FUTURE] Fetching history data...");
                Object historyData = historyServiceWebClient
                        .get()
                        .uri("/api/history")
                        .retrieve()
                        .bodyToMono(Object.class)
                        .timeout(Duration.ofSeconds(5))
                        .block();

                Map<String, Object> result = new HashMap<>();
                result.put("service", "history-service");
                result.put("data", historyData);
                return result;
            } catch (Exception e) {
                log.error("[COMPLETABLE FUTURE] Error fetching history data: {}", e.getMessage());
                Map<String, Object> errorResult = new HashMap<>();
                errorResult.put("service", "history-service");
                errorResult.put("error", e.getMessage());
                return errorResult;
            }
        });

        // Combine both futures
        return auditFuture.thenCombine(historyFuture, (audit, history) -> {
            Map<String, Object> aggregated = new HashMap<>();
            aggregated.put("audit", audit);
            aggregated.put("history", history);
            aggregated.put("aggregatedAt", System.currentTimeMillis());
            log.info("[COMPLETABLE FUTURE] Successfully aggregated data");
            return aggregated;
        });
    }

    /**
     * Pattern 4: Fallback pattern with async calls
     * Demonstrates resilience - if one service fails, continue with others
     */
    public Mono<Map<String, Object>> aggregateWithFallback() {
        log.info("[ASYNC REST WITH FALLBACK] Starting async calls with fallback");

        Mono<Map<String, Object>> auditMono = fetchServiceData(auditServiceWebClient, "/api/audit", "audit-service")
                .onErrorResume(error -> {
                    log.warn("[FALLBACK] Audit service unavailable, using fallback data");
                    Map<String, Object> fallback = new HashMap<>();
                    fallback.put("service", "audit-service");
                    fallback.put("status", "unavailable");
                    fallback.put("fallback", true);
                    return Mono.just(fallback);
                });

        Mono<Map<String, Object>> historyMono = fetchServiceData(historyServiceWebClient, "/api/history", "history-service")
                .onErrorResume(error -> {
                    log.warn("[FALLBACK] History service unavailable, using fallback data");
                    Map<String, Object> fallback = new HashMap<>();
                    fallback.put("service", "history-service");
                    fallback.put("status", "unavailable");
                    fallback.put("fallback", true);
                    return Mono.just(fallback);
                });

        return Mono.zip(auditMono, historyMono)
                .map(tuple -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("audit", tuple.getT1());
                    result.put("history", tuple.getT2());
                    result.put("aggregatedAt", System.currentTimeMillis());
                    return result;
                });
    }

    /**
     * Helper method to fetch data from a service
     */
    private Mono<Map<String, Object>> fetchServiceData(WebClient webClient, String uri, String serviceName) {
        return webClient
                .get()
                .uri(uri)
                .retrieve()
                .bodyToMono(Object.class)
                .timeout(Duration.ofSeconds(5))
                .map(data -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("service", serviceName);
                    result.put("data", data);
                    result.put("status", "success");
                    return result;
                })
                .doOnError(error -> log.error("[ASYNC REST] Error fetching from {}: {}", serviceName, error.getMessage()));
    }
}
