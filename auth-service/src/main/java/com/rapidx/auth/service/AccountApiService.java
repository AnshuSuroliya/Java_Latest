package com.rapidx.auth.service;

/**
 * Service interface for calling account-service microservice REST APIs.
 * Pattern: Microservice-to-microservice communication interface.
 *
 * This demonstrates calling another microservice's REST endpoints with:
 * - WebClient for reactive REST calls
 * - OAuth authentication
 * - Retry logic
 * - Async operations
 */
public interface AccountApiService {

    /**
     * Call account-service to update family information.
     * Pattern: GET call to another microservice endpoint.
     *
     * @param accountId Account ID to update
     * @param familyName New family name
     * @param <T> Response type
     */
    <T> void updateAccountFamily(String accountId, String familyName, Class<T> responseType);

    /**
     * Call account-service to update account status.
     * Pattern: POST call to another microservice endpoint with request body.
     *
     * @param accountData Account data with updated status
     * @param accountId Account ID for tracking
     * @param <T> Response type
     */
    <T> void updateAccountStatus(Object accountData, String accountId, Class<T> responseType);

    /**
     * Call account-service to create new account.
     * Pattern: POST call to create resource in another microservice.
     *
     * @param accountData Account data to create
     * @param <T> Response type
     */
    <T> void createAccount(Object accountData, Class<T> responseType);

    /**
     * Call account-service to verify account exists.
     * Pattern: GET call to verify resource in another microservice.
     *
     * @param accountId Account ID to verify
     * @param <T> Response type
     */
    <T> void verifyAccount(String accountId, Class<T> responseType);

    /**
     * Call account-service to delete account.
     * Pattern: POST/DELETE call to delete resource in another microservice.
     *
     * @param accountId Account ID to delete
     * @param <T> Response type
     */
    <T> void deleteAccount(String accountId, Class<T> responseType);
}
