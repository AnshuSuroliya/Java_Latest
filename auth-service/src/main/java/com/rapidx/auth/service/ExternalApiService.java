package com.rapidx.auth.service;

/**
 * Service interface for external API integration in auth-service.
 * Pattern: Service layer abstraction for external REST API calls.
 */
public interface ExternalApiService {

    /**
     * Perform asynchronous GET request to external service.
     * Pattern: Async REST call with OAuth authentication and retry logic.
     *
     * @param url Complete URL of the external endpoint
     * @param userId User ID for tracking/logging
     * @param operation Operation type (e.g., USER_VERIFY, PROFILE_SYNC)
     * @param responseType Expected response class type
     * @param <T> Generic response type
     */
    <T> void get(String url, Object userId, String operation, Class<T> responseType);

    /**
     * Perform asynchronous POST request to external service.
     * Pattern: Async REST call with request body, OAuth authentication, and retry logic.
     *
     * @param url Complete URL of the external endpoint
     * @param requestBody Request payload to send
     * @param userId User ID for tracking/logging
     * @param operation Operation type (e.g., USER_CREATE, PROFILE_UPDATE)
     * @param responseType Expected response class type
     * @param <T> Generic response type
     */
    <T> void post(String url, Object requestBody, Object userId, String operation, Class<T> responseType);

    /**
     * Perform asynchronous PUT request to external service.
     * Pattern: Async REST call for update operations.
     *
     * @param url Complete URL of the external endpoint
     * @param requestBody Request payload to send
     * @param userId User ID for tracking/logging
     * @param operation Operation type (e.g., USER_UPDATE)
     * @param responseType Expected response class type
     * @param <T> Generic response type
     */
    <T> void put(String url, Object requestBody, Object userId, String operation, Class<T> responseType);
}
