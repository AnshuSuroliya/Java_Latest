package com.rapidx.auth.controller;

import com.rapidx.auth.dto.UserDto;
import com.rapidx.auth.service.UserAccountSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * User-Account Controller demonstrating microservice-to-microservice communication.
 *
 * Pattern: Controller in auth-service that triggers operations in account-service.
 * Complete flow:
 * 1. External client → UserAccountController (this controller)
 * 2. UserAccountController → UserAccountSyncService (business logic)
 * 3. UserAccountSyncService → AccountApiService (microservice API client)
 * 4. AccountApiService → account-service REST endpoints (external microservice)
 *
 * This demonstrates inter-service communication patterns in microservices architecture.
 */
@RestController
@RequestMapping("/api/user-accounts")
@Tag(name = "User-Account Integration", description = "Endpoints demonstrating auth-service calling account-service")
public class UserAccountController {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserAccountController.class);

    @Autowired
    private UserAccountSyncService userAccountSyncService;

    @Value("${bypassPingAuth:false}")
    private String bypassPingAuth;

    @Value("${account.service.bypass:false}")
    private boolean bypassAccountService;

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "createdDate", "password");
    }

    /**
     * Create user with associated account in account-service.
     * Pattern: POST endpoint triggering cross-microservice operation.
     */
    @Operation(
            summary = "Create user and associated account",
            description = "Creates user in auth-service and automatically creates associated account in account-service via REST API call"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User and account created successfully"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/create-with-account", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<UserDto> createUserWithAccount(
            @Parameter(description = "User data to create", required = true)
            @RequestBody UserDto userDto) {

        LOGGER.info("USER-ACCOUNT API: Create user with account request. Username: {}", userDto.getUsername());

        // Pattern: Controller calls business service which triggers inter-service call
        UserDto createdUser = userAccountSyncService.createUserWithAccount(userDto);

        LOGGER.info("User and account creation initiated. UserId: {}", createdUser.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    /**
     * Update user's account family in account-service.
     * Pattern: PUT endpoint with cross-service update.
     */
    @Operation(
            summary = "Update user's account family information",
            description = "Updates user's associated account family name in account-service via REST API call"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Family updated successfully"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User or account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PutMapping(value = "/{userId}/account/{accountId}/family", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, String>> updateAccountFamily(
            @Parameter(description = "User ID", required = true)
            @PathVariable("userId") Long userId,
            @Parameter(description = "Account ID", required = true)
            @PathVariable("accountId") String accountId,
            @Parameter(description = "New family name", required = true)
            @RequestParam("familyName") String familyName) {

        LOGGER.info("USER-ACCOUNT API: Update account family. UserId: {}, AccountId: {}, Family: {}",
                userId, accountId, familyName);

        // Pattern: Trigger cross-service update operation
        userAccountSyncService.updateUserAccountFamily(userId, accountId, familyName);

        Map<String, String> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Account family update initiated");
        response.put("userId", String.valueOf(userId));
        response.put("accountId", accountId);

        LOGGER.info("Account family update request sent to account-service");
        return ResponseEntity.ok(response);
    }

    /**
     * Update user and account status synchronously.
     * Pattern: Synchronized status update across microservices.
     */
    @Operation(
            summary = "Update user and account status",
            description = "Updates user status in auth-service and syncs with account status in account-service"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Status updated successfully"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User or account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PutMapping(value = "/{userId}/account/{accountId}/status", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, String>> updateUserAndAccountStatus(
            @Parameter(description = "User ID", required = true)
            @PathVariable("userId") Long userId,
            @Parameter(description = "Account ID", required = true)
            @PathVariable("accountId") String accountId,
            @Parameter(description = "New status value", required = true)
            @RequestParam("status") String status) {

        LOGGER.info("USER-ACCOUNT API: Update user and account status. UserId: {}, AccountId: {}, Status: {}",
                userId, accountId, status);

        // Pattern: Cross-service status synchronization
        userAccountSyncService.updateUserAndAccountStatus(userId, accountId, status);

        Map<String, String> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Status update initiated across services");
        response.put("userId", String.valueOf(userId));
        response.put("accountId", accountId);
        response.put("newStatus", status);

        LOGGER.info("Status update completed in both services");
        return ResponseEntity.ok(response);
    }

    /**
     * Verify user and associated account.
     * Pattern: Cross-service verification endpoint.
     */
    @Operation(
            summary = "Verify user and associated account",
            description = "Verifies user exists in auth-service and associated account exists in account-service"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Verification completed"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User or account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/{userId}/account/{accountId}/verify", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> verifyUserAndAccount(
            @Parameter(description = "User ID", required = true)
            @PathVariable("userId") Long userId,
            @Parameter(description = "Account ID", required = true)
            @PathVariable("accountId") String accountId) {

        LOGGER.info("USER-ACCOUNT API: Verify user and account. UserId: {}, AccountId: {}", userId, accountId);

        // Pattern: Cross-service verification
        boolean verified = userAccountSyncService.verifyUserAndAccount(userId, accountId);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("verified", verified);
        response.put("userId", userId);
        response.put("accountId", accountId);
        response.put("message", "Verification completed across services");

        LOGGER.info("User and account verification completed. Result: {}", verified);
        return ResponseEntity.ok(response);
    }

    /**
     * Delete user and associated account.
     * Pattern: Cascading delete across microservices.
     */
    @Operation(
            summary = "Delete user and associated account",
            description = "Deletes user from auth-service and associated account from account-service"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User and account deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User or account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @DeleteMapping(value = "/{userId}/account/{accountId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteUserAndAccount(
            @Parameter(description = "User ID", required = true)
            @PathVariable("userId") Long userId,
            @Parameter(description = "Account ID", required = true)
            @PathVariable("accountId") String accountId) {

        LOGGER.info("USER-ACCOUNT API: Delete user and account. UserId: {}, AccountId: {}", userId, accountId);

        // Pattern: Cascading delete across microservices
        userAccountSyncService.deleteUserAndAccount(userId, accountId);

        LOGGER.info("User and account deletion initiated");
        return ResponseEntity.noContent().build();
    }

    /**
     * Register user with automatic account creation.
     * Pattern: Registration flow spanning multiple microservices.
     */
    @Operation(
            summary = "Register user with automatic account creation",
            description = "Registers new user and automatically creates associated account in account-service"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User registered and account created"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "409", description = "User already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/register", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<UserDto> registerWithAccount(
            @Parameter(description = "User registration data", required = true)
            @RequestBody UserDto userDto,
            @Parameter(description = "Organization ID for account", required = true)
            @RequestParam("orgId") Integer organizationId) {

        LOGGER.info("USER-ACCOUNT API: Register user with account. Username: {}, OrgId: {}",
                userDto.getUsername(), organizationId);

        // Pattern: Registration spanning multiple microservices
        UserDto registeredUser = userAccountSyncService.registerUserWithAccount(userDto, organizationId);

        LOGGER.info("User registered with auto-account creation. UserId: {}", registeredUser.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(registeredUser);
    }

    /**
     * Login with account verification.
     * Pattern: Login with cross-service account status check.
     */
    @Operation(
            summary = "Login with account verification",
            description = "Authenticates user and verifies associated account is active in account-service"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials or inactive account"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/login-with-account-check", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> loginWithAccountCheck(
            @Parameter(description = "Username", required = true)
            @RequestParam("username") String username,
            @Parameter(description = "Account ID", required = true)
            @RequestParam("accountId") String accountId) {

        LOGGER.info("USER-ACCOUNT API: Login with account check. Username: {}, AccountId: {}", username, accountId);

        // Pattern: Login with cross-service account verification
        boolean loginSuccess = userAccountSyncService.loginWithAccountVerification(username, accountId);

        Map<String, Object> response = new HashMap<>();
        response.put("status", loginSuccess ? "SUCCESS" : "FAILED");
        response.put("message", "Login processed with account verification");
        response.put("username", username);
        response.put("accountId", accountId);

        LOGGER.info("Login with account verification completed. Success: {}", loginSuccess);
        return ResponseEntity.ok(response);
    }

    /**
     * Health check showing inter-service configuration.
     * Pattern: Health endpoint displaying microservice integration status.
     */
    @Operation(summary = "Health check with inter-service configuration")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Service is healthy"),
            @ApiResponse(responseCode = "503", description = "Service unavailable")
    })
    @GetMapping(value = "/health", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "user-account-integration");

        Map<String, Object> config = new HashMap<>();
        config.put("bypassPingAuth", Boolean.parseBoolean(bypassPingAuth));
        config.put("bypassAccountService", bypassAccountService);
        health.put("configuration", config);

        return ResponseEntity.ok(health);
    }
}
