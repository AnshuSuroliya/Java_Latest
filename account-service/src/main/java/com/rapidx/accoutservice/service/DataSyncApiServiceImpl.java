package com.rapidx.accoutservice.service;

import com.rapidx.accoutservice.client.OAuthTokenCache;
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
 * Implementation of DataSyncApiService with WebClient, async operations, and retry logic.
 * This demonstrates all the key patterns:
 * - WebClient for REST calls
 * - @Async for asynchronous execution
 * - OAuth token caching
 * - Retry mechanism with backoff
 * - Feature flags for bypass
 * - Error handling
 */
@Service
public class DataSyncApiServiceImpl implements DataSyncApiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DataSyncApiServiceImpl.class);

    private final WebClient webClient;

    @Autowired
    private OAuthTokenCache oAuthTokenCache;

    // Feature flag pattern: Bypass data sync for testing/development
    @Value("${oin.sync.bypass:false}")
    private boolean byPassOinSync;

    // Retry configuration
    @Value("${api.retries.max:3}")
    private long apiRetriesMax;

    @Value("${api.retries.delay:2}")
    private long apiRetriesDelay;

    // Data sync service URL
    @Value("${data.sync.service.url:http://localhost:8090}")
    private String dataSyncServiceURL;

    /**
     * Constructor injection of WebClient.
     * Pattern: Using WebClient.Builder for custom WebClient configuration.
     */
    public DataSyncApiServiceImpl(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Asynchronous GET call to external data sync service.
     * Pattern: @Async annotation with custom thread pool, WebClient, retry logic.
     *
     * @Override annotation indicates interface implementation
     * @Async specifies custom thread pool for async execution
     */
    @Override
    @Async("oinDataSyncThreadpool")
    public <T> void get(String uri, Object objectId, String operation, Class<T> responseType) {
        // Feature flag pattern: Skip execution if bypass is enabled
        if (!byPassOinSync) {
            try {
                // Simulate delay for demo purposes
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            LOGGER.info("ORG API: OIN Sync Get service call started... for URL-{} Primary Key-{} Operation-{} Thread name {}",
                    uri, objectId, operation, Thread.currentThread().getName());

            // WebClient pattern: Reactive REST call with headers, error handling, and retry
            webClient.get()
                    .uri(uri)
                    // OAuth token caching pattern: Add authorization header
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    // Exchange pattern: Handle response with custom logic
                    .exchangeToMono(clientResponse -> {
                        LOGGER.info("Received response from OIN Sync application with status code {}",
                                clientResponse.statusCode().value());

                        // Error handling pattern: Check status codes and throw custom exceptions
                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new UcsApiException(
                                    HttpStatus.valueOf(clientResponse.statusCode().value()),
                                    "Org API :: URL is wrong "
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new UcsApiException(
                                    HttpStatus.valueOf(clientResponse.statusCode().value()),
                                    " Org API :: Error occurred in OIN Sync :: for more details check OIN sync logs"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    // Retry pattern: Exponential backoff with jitter
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            // Logging after each retry
                            .doAfterRetry(retrySignal ->
                                    LOGGER.info("Retried {} times", retrySignal.totalRetries()))
                            // Custom exception on retry exhaustion
                            .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) ->
                                    new UcsApiException(
                                            HttpStatus.valueOf(500),
                                            " Retries exhausted ",
                                            retrySignal.failure()
                                    ))
                    )
                    // Success callback
                    .doOnSuccess(response ->
                            LOGGER.info("Received reply from {} Primary Key-{} Operation-{} Thread name {} with response {}",
                                    uri, objectId, operation, Thread.currentThread().getName(), response))
                    // Subscribe to execute the reactive chain
                    .subscribe();
        }
    }

    /**
     * Asynchronous POST call to external data sync service.
     * Pattern: Similar to GET but with request body.
     */
    @Override
    @Async("oinDataSyncThreadpool")
    public <T> void post(String uri, Object requestBody, Object objectId, String operation, Class<T> responseType) {
        if (!byPassOinSync) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            LOGGER.info("ORG API: OIN Sync Post service call started... for URL-{} Primary Key-{} Operation-{}",
                    uri, objectId, operation);

            webClient.post()
                    .uri(uri)
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    // POST pattern: Add request body
                    .bodyValue(requestBody)
                    .exchangeToMono(clientResponse -> {
                        LOGGER.info("Received response from OIN Sync application with status code {}",
                                clientResponse.statusCode().value());

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new UcsApiException(
                                    HttpStatus.valueOf(clientResponse.statusCode().value()),
                                    "Org API :: Bad request"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new UcsApiException(
                                    HttpStatus.valueOf(clientResponse.statusCode().value()),
                                    " Org API :: Error occurred"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal -> LOGGER.info("Retried {}", retrySignal.totalRetries()))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("Post call successful for {} with response {}", uri, response))
                    .subscribe();
        }
    }

    /**
     * Custom API Exception class.
     * Pattern: Custom exception for API errors.
     */
    public static class UcsApiException extends RuntimeException {
        private final HttpStatus httpStatus;

        public UcsApiException(HttpStatus httpStatus, String message) {
            super(message);
            this.httpStatus = httpStatus;
        }

        public UcsApiException(HttpStatus httpStatus, String message, Throwable cause) {
            super(message, cause);
            this.httpStatus = httpStatus;
        }

        public HttpStatus getHttpStatus() {
            return httpStatus;
        }
    }
}
