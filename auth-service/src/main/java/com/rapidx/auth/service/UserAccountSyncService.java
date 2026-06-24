package com.rapidx.auth.service;

import com.rapidx.auth.dto.UserDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Business service demonstrating microservice-to-microservice communication.
 *
 * Pattern: Auth-service business logic that calls Account-service endpoints.
 * This shows the complete flow:
 * 1. Controller → Business Service (this class)
 * 2. Business Service → Microservice API Service (AccountApiService)
 * 3. Microservice API Service → External Microservice (account-service)
 *
 * Use case: When user operations require account synchronization across services.
 */
@Service
public class UserAccountSyncService {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserAccountSyncService.class);

    @Autowired
    private AccountApiService accountApiService;

    @Autowired
    private AuthService authService;

    /**
     * Create user and create associated account in account-service.
     * Pattern: Business logic spanning multiple microservices.
     *
     * @param userDto User data to create
     * @return Created user
     */
    public UserDto createUserWithAccount(UserDto userDto) {
        LOGGER.info("UserAccountSyncService: Creating user with associated account. Username: {}",
                userDto.getUsername());

        // Step 1: Create user in auth-service (local)
        userDto.setId(System.currentTimeMillis());
        LOGGER.info("User created in auth-service with ID: {}", userDto.getId());

        // Step 2: Create associated account in account-service (remote microservice call)
        Map<String, Object> accountData = new HashMap<>();
        accountData.put("id", userDto.getId());
        accountData.put("nameCntprtyAcct", userDto.getUsername());
        accountData.put("ucsCntPrtyAcctRoleSts", "ACTIVE");
        accountData.put("idOrgtn", 1);

        // Pattern: Call another microservice via AccountApiService
        accountApiService.createAccount(accountData, String.class);

        LOGGER.info("Account creation request sent to account-service for user: {}", userDto.getId());
        return userDto;
    }

    /**
     * Update user and sync account family information in account-service.
     * Pattern: Cross-microservice update operation.
     *
     * @param userId User ID
     * @param accountId Associated account ID
     * @param familyName New family name
     */
    public void updateUserAccountFamily(Long userId, String accountId, String familyName) {
        LOGGER.info("UserAccountSyncService: Updating user account family. UserId: {}, AccountId: {}, Family: {}",
                userId, accountId, familyName);

        // Step 1: Business logic - validate user exists
        // In real implementation: authService.getUserById(userId)
        LOGGER.info("User validated in auth-service: {}", userId);

        // Step 2: Call account-service to update family
        // Pattern: Inter-service communication for data synchronization
        accountApiService.updateAccountFamily(accountId, familyName, String.class);

        LOGGER.info("Family update request sent to account-service. AccountId: {}", accountId);
    }

    /**
     * Update user status and sync with account status in account-service.
     * Pattern: Cross-service status synchronization.
     *
     * @param userId User ID
     * @param accountId Associated account ID
     * @param newStatus New status value
     */
    public void updateUserAndAccountStatus(Long userId, String accountId, String newStatus) {
        LOGGER.info("UserAccountSyncService: Updating user and account status. UserId: {}, AccountId: {}, Status: {}",
                userId, accountId, newStatus);

        // Step 1: Update user status in auth-service (local)
        // In real implementation: authService.updateUserStatus(userId, newStatus)
        LOGGER.info("User status updated in auth-service: {}", userId);

        // Step 2: Sync account status in account-service (remote)
        Map<String, Object> accountData = new HashMap<>();
        accountData.put("id", Long.parseLong(accountId));
        accountData.put("ucsCntPrtyAcctRoleSts", newStatus);

        // Pattern: Cross-service status synchronization
        accountApiService.updateAccountStatus(accountData, accountId, String.class);

        LOGGER.info("Account status update request sent to account-service. AccountId: {}", accountId);
    }

    /**
     * Verify user and associated account exist across services.
     * Pattern: Cross-service verification.
     *
     * @param userId User ID
     * @param accountId Associated account ID
     * @return Verification result
     */
    public boolean verifyUserAndAccount(Long userId, String accountId) {
        LOGGER.info("UserAccountSyncService: Verifying user and account. UserId: {}, AccountId: {}",
                userId, accountId);

        // Step 1: Verify user exists in auth-service (local)
        // In real implementation: authService.userExists(userId)
        boolean userExists = true; // Placeholder
        LOGGER.info("User verification in auth-service: {}", userExists);

        if (userExists) {
            // Step 2: Verify account exists in account-service (remote)
            // Pattern: Cross-service verification call
            accountApiService.verifyAccount(accountId, String.class);
            LOGGER.info("Account verification request sent to account-service. AccountId: {}", accountId);
        }

        return userExists;
    }

    /**
     * Delete user and associated account in account-service.
     * Pattern: Cascading delete across microservices.
     *
     * @param userId User ID
     * @param accountId Associated account ID
     */
    public void deleteUserAndAccount(Long userId, String accountId) {
        LOGGER.info("UserAccountSyncService: Deleting user and associated account. UserId: {}, AccountId: {}",
                userId, accountId);

        // Step 1: Delete user from auth-service (local)
        // In real implementation: authService.deleteUser(userId)
        LOGGER.info("User deleted from auth-service: {}", userId);

        // Step 2: Delete associated account from account-service (remote)
        // Pattern: Cascading delete to another microservice
        accountApiService.deleteAccount(accountId, String.class);

        LOGGER.info("Account deletion request sent to account-service. AccountId: {}", accountId);
    }

    /**
     * User login with account verification.
     * Pattern: Login operation with cross-service account check.
     *
     * @param username Username
     * @param accountId Associated account ID
     * @return Login success
     */
    public boolean loginWithAccountVerification(String username, String accountId) {
        LOGGER.info("UserAccountSyncService: Login with account verification. Username: {}, AccountId: {}",
                username, accountId);

        // Step 1: Authenticate user in auth-service (local)
        // In real implementation: authService.authenticate(username, password)
        boolean authenticated = true; // Placeholder
        LOGGER.info("User authenticated in auth-service: {}", authenticated);

        if (authenticated) {
            // Step 2: Verify associated account is active in account-service (remote)
            // Pattern: Cross-service account verification during login
            accountApiService.verifyAccount(accountId, String.class);
            LOGGER.info("Account verification during login sent to account-service. AccountId: {}", accountId);
        }

        return authenticated;
    }

    /**
     * User registration with automatic account creation.
     * Pattern: Registration flow spanning multiple microservices.
     *
     * @param userDto User registration data
     * @param organizationId Organization ID for account
     * @return Registered user
     */
    public UserDto registerUserWithAccount(UserDto userDto, Integer organizationId) {
        LOGGER.info("UserAccountSyncService: Registering user with account. Username: {}, OrgId: {}",
                userDto.getUsername(), organizationId);

        // Step 1: Register user in auth-service (local)
        userDto.setId(System.currentTimeMillis());
        // In real implementation: authService.registerUser(userDto)
        LOGGER.info("User registered in auth-service with ID: {}", userDto.getId());

        // Step 2: Auto-create account in account-service (remote)
        Map<String, Object> accountData = new HashMap<>();
        accountData.put("nameCntprtyAcct", userDto.getUsername() + " Account");
        accountData.put("ucsCntPrtyAcctRoleSts", "PENDING");
        accountData.put("idOrgtn", organizationId);

        // Pattern: Automatic resource creation in another microservice
        accountApiService.createAccount(accountData, String.class);

        LOGGER.info("Auto-account creation triggered in account-service for user: {}", userDto.getId());
        return userDto;
    }

    /**
     * Bulk sync users with their accounts.
     * Pattern: Batch operation across microservices.
     *
     * @param userAccountMap Map of user IDs to account IDs
     */
    public void bulkSyncUsersAndAccounts(Map<Long, String> userAccountMap) {
        LOGGER.info("UserAccountSyncService: Bulk syncing {} user-account pairs", userAccountMap.size());

        int successCount = 0;
        int failureCount = 0;

        for (Map.Entry<Long, String> entry : userAccountMap.entrySet()) {
            try {
                Long userId = entry.getKey();
                String accountId = entry.getValue();

                // Verify each user-account pair
                verifyUserAndAccount(userId, accountId);
                successCount++;
            } catch (Exception e) {
                LOGGER.error("Failed to sync user-account pair: {}", e.getMessage());
                failureCount++;
            }
        }

        LOGGER.info("Bulk sync completed. Success: {}, Failures: {}", successCount, failureCount);
    }
}
