package com.rapidx.auth.service;

import com.rapidx.auth.client.OAuthTokenCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import java.time.Duration;

/**
 * Implementation of ExternalApiService demonstrating all key patterns:
 * - WebClient for reactive REST calls
 * - @Async for non-blocking asynchronous execution
 * - OAuth token caching for authorization
 * - Retry mechanism with exponential backoff
 * - Feature flags for bypass/testing
 * - Comprehensive error handling and logging
 */
@Service
public class ExternalApiServiceImpl implements ExternalApiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ExternalApiServiceImpl.class);

    private final WebClient webClient;

    @Autowired
    private OAuthTokenCache oAuthTokenCache;

    // Feature flag: Bypass external API calls for testing
    @Value("${external.api.bypass:false}")
    private boolean bypassExternalApi;

    // Retry configuration values
    @Value("${api.retries.max:3}")
    private long apiRetriesMax;

    @Value("${api.retries.delay:2}")
    private long apiRetriesDelay;

    // External service base URL
    @Value("${external.service.url:http://localhost:9090}")
    private String externalServiceUrl;

    /**
     * Constructor with WebClient.Builder injection.
     * Pattern: Dependency injection for testability and configuration.
     */
    public ExternalApiServiceImpl(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Asynchronous GET call to external service.
     * Pattern: @Async annotation enables non-blocking execution in separate thread pool.
     *
     * @Override indicates interface implementation
     * @Async("userSyncThreadpool") specifies custom thread pool executor
     */
    @Override
    @Async("userSyncThreadpool")
    public <T> void get(String url, Object userId, String operation, Class<T> responseType) {
        // Feature flag pattern: Skip execution if bypass is enabled
        if (!bypassExternalApi) {
            try {
                // Simulate processing delay
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            LOGGER.info("AUTH API: External service GET call started... URL={} UserId={} Operation={} Thread={}",
                    url, userId, operation, Thread.currentThread().getName());

            // WebClient reactive call pattern
            webClient.get()
                    .uri(url)
                    // OAuth token pattern: Add Authorization header with cached token
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    // Exchange pattern: Custom response handling
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received response from external service with status code: {}", statusCode);

                        // Error handling pattern: Check status codes and throw appropriate exceptions
                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new ExternalApiException(
                                    HttpStatus.valueOf(statusCode),
                                    "Auth API :: Client error - URL may be incorrect"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new ExternalApiException(
                                    HttpStatus.valueOf(statusCode),
                                    "Auth API :: Server error in external service"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    // Retry pattern: Exponential backoff with configurable parameters
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d) // No jitter for consistent retry intervals
                            // Callback after each retry attempt
                            .doAfterRetry(retrySignal ->
                                    LOGGER.info("Retried {} times for userId={}", retrySignal.totalRetries(), userId))
                            // Custom exception when retries exhausted
                            .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) ->
                                    new ExternalApiException(
                                            HttpStatus.valueOf(500),
                                            "Retries exhausted for operation: " + operation,
                                            retrySignal.failure()
                                    ))
                    )
                    // Success callback
                    .doOnSuccess(response ->
                            LOGGER.info("GET call successful. URL={} UserId={} Operation={} Thread={} Response={}",
                                    url, userId, operation, Thread.currentThread().getName(), response))
                    // Error callback
                    .doOnError(error ->
                            LOGGER.error("GET call failed. URL={} UserId={} Operation={} Error={}",
                                    url, userId, operation, error.getMessage()))
                    // Subscribe to execute the reactive chain
                    .subscribe();
        } else {
            LOGGER.info("External API bypass is enabled. Skipping GET call for userId={} operation={}", userId, operation);
        }
    }

    /**
     * Asynchronous POST call to external service.
     * Pattern: Similar to GET but includes request body.
     */
    @Override
    @Async("userSyncThreadpool")
    public <T> void post(String url, Object requestBody, Object userId, String operation, Class<T> responseType) {
        if (!bypassExternalApi) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            LOGGER.info("AUTH API: External service POST call started... URL={} UserId={} Operation={}",
                    url, userId, operation);

            webClient.post()
                    .uri(url)
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    // POST pattern: Include request body
                    .bodyValue(requestBody)
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received POST response with status code: {}", statusCode);

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new ExternalApiException(
                                    HttpStatus.valueOf(statusCode),
                                    "Auth API :: Bad request for POST operation"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new ExternalApiException(
                                    HttpStatus.valueOf(statusCode),
                                    "Auth API :: Server error for POST operation"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal -> LOGGER.info("POST retry {}", retrySignal.totalRetries()))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("POST call successful. URL={} UserId={} Operation={}", url, userId, operation))
                    .doOnError(error ->
                            LOGGER.error("POST call failed. URL={} UserId={} Error={}", url, userId, error.getMessage()))
                    .subscribe();
        }
    }

    /**
     * Asynchronous PUT call to external service.
     * Pattern: Update operation with request body.
     */
    @Override
    @Async("userSyncThreadpool")
    public <T> void put(String url, Object requestBody, Object userId, String operation, Class<T> responseType) {
        if (!bypassExternalApi) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            LOGGER.info("AUTH API: External service PUT call started... URL={} UserId={} Operation={}",
                    url, userId, operation);

            webClient.put()
                    .uri(url)
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    .bodyValue(requestBody)
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received PUT response with status code: {}", statusCode);

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new ExternalApiException(
                                    HttpStatus.valueOf(statusCode),
                                    "Auth API :: Client error for PUT operation"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new ExternalApiException(
                                    HttpStatus.valueOf(statusCode),
                                    "Auth API :: Server error for PUT operation"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal -> LOGGER.info("PUT retry {}", retrySignal.totalRetries()))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("PUT call successful. URL={} UserId={}", url, userId))
                    .subscribe();
        }
    }

    /**
     * Custom exception for external API errors.
     * Pattern: Domain-specific exception with HTTP status.
     */
    public static class ExternalApiException extends RuntimeException {
        private final HttpStatus httpStatus;

        public ExternalApiException(HttpStatus httpStatus, String message) {
            super(message);
            this.httpStatus = httpStatus;
        }

        public ExternalApiException(HttpStatus httpStatus, String message, Throwable cause) {
            super(message, cause);
            this.httpStatus = httpStatus;
        }

        public HttpStatus getHttpStatus() {
            return httpStatus;
        }
    }
}
