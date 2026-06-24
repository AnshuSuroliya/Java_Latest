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
 * Implementation for calling account-service microservice REST APIs.
 *
 * Pattern: Microservice-to-microservice communication using WebClient.
 * This demonstrates:
 * - Auth-service calling account-service REST endpoints
 * - WebClient for reactive HTTP calls
 * - OAuth token for inter-service authentication
 * - Retry mechanism with exponential backoff
 * - @Async for non-blocking operations
 * - Feature flags for testing
 * - Comprehensive error handling
 */
@Service
public class AccountApiServiceImpl implements AccountApiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AccountApiServiceImpl.class);

    private final WebClient webClient;

    @Autowired
    private OAuthTokenCache oAuthTokenCache;

    // Account service configuration
    @Value("${account.service.url:http://localhost:8081}")
    private String accountServiceUrl;

    // Feature flag: Bypass account service calls
    @Value("${account.service.bypass:false}")
    private boolean bypassAccountService;

    // Retry configuration
    @Value("${api.retries.max:3}")
    private long apiRetriesMax;

    @Value("${api.retries.delay:2}")
    private long apiRetriesDelay;

    /**
     * Constructor with WebClient.Builder injection.
     * Pattern: Dependency injection for WebClient configuration.
     */
    public AccountApiServiceImpl(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Call account-service to update family information.
     * Pattern: Microservice GET call with query parameters.
     */
    @Override
    @Async("accountServiceThreadpool")
    public <T> void updateAccountFamily(String accountId, String familyName, Class<T> responseType) {
        if (!bypassAccountService) {
            try {
                Thread.sleep(1000); // Simulate processing
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            String url = accountServiceUrl + "/account/update-family/" + accountId + "?familyName=" + familyName;

            LOGGER.info("AUTH->ACCOUNT API: Calling account-service to update family. URL: {}, AccountID: {}",
                    url, accountId);

            // Pattern: WebClient GET call to another microservice
            webClient.get()
                    .uri(url)
                    // Pattern: Add OAuth token for inter-service authentication
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received response from account-service with status code: {}", statusCode);

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Client error for family update"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Server error for family update"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    // Pattern: Retry with exponential backoff
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal ->
                                    LOGGER.info("Retrying account-service call. Attempt: {}", retrySignal.totalRetries()))
                            .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) ->
                                    new MicroserviceCallException(
                                            HttpStatus.valueOf(500),
                                            "Retries exhausted for account-service family update",
                                            retrySignal.failure()
                                    ))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("AUTH->ACCOUNT API: Family update successful. AccountID: {}, Response: {}",
                                    accountId, response))
                    .doOnError(error ->
                            LOGGER.error("AUTH->ACCOUNT API: Family update failed. AccountID: {}, Error: {}",
                                    accountId, error.getMessage()))
                    .subscribe();
        } else {
            LOGGER.info("Account service calls are bypassed. Skipping family update for accountId: {}", accountId);
        }
    }

    /**
     * Call account-service to update account status.
     * Pattern: Microservice POST call with request body.
     */
    @Override
    @Async("accountServiceThreadpool")
    public <T> void updateAccountStatus(Object accountData, String accountId, Class<T> responseType) {
        if (!bypassAccountService) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            String url = accountServiceUrl + "/account/status-update";

            LOGGER.info("AUTH->ACCOUNT API: Calling account-service to update status. URL: {}, AccountID: {}",
                    url, accountId);

            // Pattern: WebClient POST call with request body to another microservice
            webClient.post()
                    .uri(url)
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    // Pattern: Send request body to another microservice
                    .bodyValue(accountData)
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received response from account-service with status code: {}", statusCode);

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Client error for status update"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Server error for status update"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal -> LOGGER.info("Retry attempt: {}", retrySignal.totalRetries()))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("AUTH->ACCOUNT API: Status update successful. AccountID: {}", accountId))
                    .subscribe();
        }
    }

    /**
     * Call account-service to create new account.
     * Pattern: Microservice POST call for resource creation.
     */
    @Override
    @Async("accountServiceThreadpool")
    public <T> void createAccount(Object accountData, Class<T> responseType) {
        if (!bypassAccountService) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            String url = accountServiceUrl + "/account/create";

            LOGGER.info("AUTH->ACCOUNT API: Calling account-service to create account. URL: {}", url);

            webClient.post()
                    .uri(url)
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    .bodyValue(accountData)
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received response from account-service with status code: {}", statusCode);

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Client error for account creation"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Server error for account creation"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal -> LOGGER.info("Retry attempt: {}", retrySignal.totalRetries()))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("AUTH->ACCOUNT API: Account creation successful. Response: {}", response))
                    .subscribe();
        }
    }

    /**
     * Call account-service to verify account exists.
     * Pattern: Microservice GET call for verification.
     */
    @Override
    @Async("accountServiceThreadpool")
    public <T> void verifyAccount(String accountId, Class<T> responseType) {
        if (!bypassAccountService) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            String url = accountServiceUrl + "/account/verify/" + accountId;

            LOGGER.info("AUTH->ACCOUNT API: Calling account-service to verify account. URL: {}, AccountID: {}",
                    url, accountId);

            webClient.get()
                    .uri(url)
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received response from account-service with status code: {}", statusCode);

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Account not found for verification"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Server error for verification"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal -> LOGGER.info("Retry attempt: {}", retrySignal.totalRetries()))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("AUTH->ACCOUNT API: Account verification successful. AccountID: {}", accountId))
                    .subscribe();
        }
    }

    /**
     * Call account-service to delete account.
     * Pattern: Microservice POST/DELETE call for resource deletion.
     */
    @Override
    @Async("accountServiceThreadpool")
    public <T> void deleteAccount(String accountId, Class<T> responseType) {
        if (!bypassAccountService) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Thread Interrupted exception ", e);
            }

            String url = accountServiceUrl + "/account/delete/" + accountId;

            LOGGER.info("AUTH->ACCOUNT API: Calling account-service to delete account. URL: {}, AccountID: {}",
                    url, accountId);

            webClient.post()
                    .uri(url)
                    .headers(h -> h.add("Authorization", oAuthTokenCache.getOAuthAccessToken()))
                    .exchangeToMono(clientResponse -> {
                        int statusCode = clientResponse.statusCode().value();
                        LOGGER.info("Received response from account-service with status code: {}", statusCode);

                        if (clientResponse.statusCode().is4xxClientError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Account not found for deletion"
                            );
                        } else if (clientResponse.statusCode().is5xxServerError()) {
                            throw new MicroserviceCallException(
                                    HttpStatus.valueOf(statusCode),
                                    "Account Service :: Server error for deletion"
                            );
                        } else {
                            return clientResponse.bodyToMono(responseType);
                        }
                    })
                    .retryWhen(Retry.backoff(apiRetriesMax, Duration.ofSeconds(apiRetriesDelay))
                            .jitter(0d)
                            .doAfterRetry(retrySignal -> LOGGER.info("Retry attempt: {}", retrySignal.totalRetries()))
                    )
                    .doOnSuccess(response ->
                            LOGGER.info("AUTH->ACCOUNT API: Account deletion successful. AccountID: {}", accountId))
                    .subscribe();
        }
    }

    /**
     * Custom exception for microservice call errors.
     * Pattern: Domain-specific exception for inter-service communication errors.
     */
    public static class MicroserviceCallException extends RuntimeException {
        private final HttpStatus httpStatus;

        public MicroserviceCallException(HttpStatus httpStatus, String message) {
            super(message);
            this.httpStatus = httpStatus;
        }

        public MicroserviceCallException(HttpStatus httpStatus, String message, Throwable cause) {
            super(message, cause);
            this.httpStatus = httpStatus;
        }

        public HttpStatus getHttpStatus() {
            return httpStatus;
        }
    }
}
