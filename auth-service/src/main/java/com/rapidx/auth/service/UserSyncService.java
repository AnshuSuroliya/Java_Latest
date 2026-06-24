package com.rapidx.auth.service;

import com.rapidx.auth.dto.UserDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Business logic service for user synchronization with external systems.
 * Pattern: Service layer that orchestrates business logic and calls external API service.
 * This demonstrates the separation of concerns:
 * - Business logic in this service
 * - External API calls in ExternalApiService
 */
@Service
public class UserSyncService {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserSyncService.class);

    @Autowired
    private ExternalApiService externalApiService;

    @Autowired
    private AuthService authService;

    @Value("${external.service.url:http://localhost:9090}")
    private String externalServiceUrl;

    /**
     * Create user and sync with external system.
     * Pattern: Business logic method that calls external API service.
     *
     * @param userDto User data to create
     * @return Created user
     */
    public UserDto createUserWithSync(UserDto userDto) {
        LOGGER.info("UserSyncService: Creating user and syncing with external system. Username: {}",
                userDto.getUsername());

        // Step 1: Create user locally (business logic)
        // In real implementation, call authService to persist user
        userDto.setId(System.currentTimeMillis());
        LOGGER.info("User created locally with ID: {}", userDto.getId());

        // Step 2: Call external API service to sync
        // Pattern: Service calling another service for external API integration
        externalApiService.post(
                externalServiceUrl + "/users",
                userDto,
                userDto.getId(),
                "USER_CREATE",
                String.class
        );

        LOGGER.info("External sync triggered for user ID: {}", userDto.getId());
        return userDto;
    }

    /**
     * Update user and sync with external system.
     * Pattern: Business logic with conditional external API call.
     *
     * @param userId User ID to update
     * @param userDto Updated user data
     * @return Updated user
     */
    public UserDto updateUserWithSync(Long userId, UserDto userDto) {
        LOGGER.info("UserSyncService: Updating user and syncing. UserId: {}", userId);

        // Step 1: Update user locally
        userDto.setId(userId);
        // In real implementation: authService.updateUser(userDto)
        LOGGER.info("User updated locally: {}", userId);

        // Step 2: Sync with external system
        externalApiService.put(
                externalServiceUrl + "/users/" + userId,
                userDto,
                userId,
                "USER_UPDATE",
                String.class
        );

        LOGGER.info("External sync triggered for user update: {}", userId);
        return userDto;
    }

    /**
     * Verify user with external system.
     * Pattern: Business logic that triggers external verification.
     *
     * @param userId User ID to verify
     */
    public void verifyUserWithExternalSystem(Long userId) {
        LOGGER.info("UserSyncService: Verifying user with external system. UserId: {}", userId);

        // Step 1: Check if user exists locally (business logic)
        // In real implementation: check if user exists in database
        boolean userExists = true; // Placeholder

        if (userExists) {
            // Step 2: Call external API service for verification
            externalApiService.get(
                    externalServiceUrl + "/users/" + userId + "/verify",
                    userId,
                    "USER_VERIFY",
                    String.class
            );
            LOGGER.info("User verification triggered for userId: {}", userId);
        } else {
            LOGGER.warn("User not found locally. Skipping external verification for userId: {}", userId);
        }
    }

    /**
     * Sync user profile with external system.
     * Pattern: Business logic that checks conditions before calling external API.
     *
     * @param userId User ID to sync
     */
    public void syncUserProfile(Long userId) {
        LOGGER.info("UserSyncService: Syncing user profile with external system. UserId: {}", userId);

        // Business logic: Check if sync is needed
        // In real implementation: check last sync time, user status, etc.
        boolean syncRequired = true; // Placeholder

        if (syncRequired) {
            externalApiService.get(
                    externalServiceUrl + "/users/" + userId + "/profile",
                    userId,
                    "PROFILE_SYNC",
                    String.class
            );
            LOGGER.info("Profile sync triggered for userId: {}", userId);
        } else {
            LOGGER.info("Profile sync not required for userId: {}", userId);
        }
    }

    /**
     * Delete user and notify external system.
     * Pattern: Business logic with post-deletion external notification.
     *
     * @param userId User ID to delete
     */
    public void deleteUserWithSync(Long userId) {
        LOGGER.info("UserSyncService: Deleting user and notifying external system. UserId: {}", userId);

        // Step 1: Delete user locally
        // In real implementation: authService.deleteUser(userId)
        LOGGER.info("User deleted locally: {}", userId);

        // Step 2: Notify external system about deletion
        externalApiService.post(
                externalServiceUrl + "/users/" + userId + "/delete",
                null,
                userId,
                "USER_DELETE",
                String.class
        );

        LOGGER.info("External system notified about user deletion: {}", userId);
    }

    /**
     * Batch sync users with external system.
     * Pattern: Business logic that processes multiple items and calls external API.
     *
     * @param userIds Array of user IDs to sync
     */
    public void batchSyncUsers(Long[] userIds) {
        LOGGER.info("UserSyncService: Batch syncing {} users", userIds.length);

        for (Long userId : userIds) {
            try {
                syncUserProfile(userId);
            } catch (Exception e) {
                LOGGER.error("Failed to sync user {}: {}", userId, e.getMessage());
                // Continue with next user
            }
        }

        LOGGER.info("Batch sync completed for {} users", userIds.length);
    }
}
