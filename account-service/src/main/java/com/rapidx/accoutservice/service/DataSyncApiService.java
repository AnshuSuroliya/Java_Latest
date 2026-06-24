package com.rapidx.accoutservice.service;

/**
 * Service interface for external Data Sync API calls.
 * This demonstrates the service layer pattern for external REST API integration.
 */
public interface DataSyncApiService {

    /**
     * Perform GET request to external data sync service asynchronously.
     * Pattern: Async REST call with retry mechanism and error handling.
     *
     * @param uri URL of the data sync endpoint
     * @param objectId Primary key to identify object
     * @param operation Operation type (e.g., FAMILY_UPDATE, STATUS_UPDATE)
     * @param responseType Expected response class type
     * @param <T> Response type parameter
     */
    <T> void get(String uri, Object objectId, String operation, Class<T> responseType);

    /**
     * Perform POST request to external data sync service asynchronously.
     * Pattern: Async REST call with request body, retry mechanism and error handling.
     *
     * @param uri URL of the data sync endpoint
     * @param requestBody Request body object to send
     * @param objectId Primary key to identify object
     * @param operation Operation type (e.g., CREATE, UPDATE)
     * @param responseType Expected response class type
     * @param <T> Response type parameter
     */
    <T> void post(String uri, Object requestBody, Object objectId, String operation, Class<T> responseType);
}
