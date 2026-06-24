package com.rapidx.auth.controller;

import com.rapidx.auth.dto.UserDto;
import com.rapidx.auth.service.AuthService;
import com.rapidx.auth.service.UserSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * User Management Controller demonstrating comprehensive REST API patterns.
 * This controller showcases:
 * - @InitBinder for web data binding security
 * - Feature flags using @Value annotation
 * - Comprehensive Swagger/OpenAPI documentation
 * - @Operation, @ApiResponses, @ApiResponse annotations
 * - Proper layering: Controller -> Service Layer -> External API Service
 * - Proper HTTP status codes and error handling
 */
@RestController
@RequestMapping("/api/user-management")
@Tag(name = "User Management", description = "Advanced user management endpoints with external sync capabilities")
public class UserManagementController {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserManagementController.class);

    @Autowired
    private AuthService authService;

    @Autowired
    private UserSyncService userSyncService;

    // Feature flag pattern: Bypass ping authentication
    @Value("${bypassPingAuth:false}")
    private String bypassPingAuth;

    // Feature flag pattern: Enable/disable external API sync
    @Value("${external.api.bypass:false}")
    private boolean bypassExternalApi;

    // External service configuration
    @Value("${external.service.url:http://localhost:9090}")
    private String externalServiceUrl;

    /**
     * InitBinder pattern: Configure data binding to prevent security vulnerabilities.
     * This method is invoked before each request to configure the WebDataBinder.
     * Pattern: Disable binding of sensitive fields to prevent mass assignment attacks.
     */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        // Security pattern: Prevent binding of sensitive or internal fields
        // Example: Prevent id, createdDate, modifiedDate from being bound in requests
        binder.setDisallowedFields("id", "createdDate", "modifiedDate", "password");
        LOGGER.debug("WebDataBinder initialized with disallowed fields: id, createdDate, modifiedDate, password");
    }

    /**
     * Get all users with pagination.
     * Pattern: GET endpoint with comprehensive Swagger documentation.
     */
    @Operation(
            summary = "Retrieve all users with pagination",
            description = "Fetches a paginated list of all users in the system. Supports sorting and filtering."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved users"),
            @ApiResponse(responseCode = "400", description = "Invalid pagination parameters"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping(value = "/users", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Page<UserDto>> getAllUsers(
            @Parameter(description = "Pagination parameters (page, size, sort)")
            @PageableDefault(size = 20) Pageable pageable) {

        LOGGER.info("AUTH API: Get all users request received. Page: {}, Size: {}",
                pageable.getPageNumber(), pageable.getPageSize());

        // Feature flag check
        if (Boolean.parseBoolean(bypassPingAuth)) {
            LOGGER.info("Bypassing Ping authentication as per feature flag");
        }

        Page<UserDto> users = authService.filterUsers(null, null, null, pageable);
        LOGGER.info("Retrieved {} users", users.getTotalElements());

        return ResponseEntity.ok(users);
    }

    /**
     * Get user by ID.
     * Pattern: GET endpoint with path variable and detailed documentation.
     */
    @Operation(
            summary = "Get user by ID",
            description = "Retrieves detailed information for a specific user by their unique identifier"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User found and returned successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid user ID format"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/users/{userId}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public @ResponseBody ResponseEntity<UserDto> getUserById(
            @Parameter(description = "User ID to retrieve", required = true)
            @PathVariable("userId") Long userId) {

        LOGGER.info("AUTH API: Get user by ID request. UserId: {}", userId);

        // Simulated user retrieval (replace with actual service call)
        UserDto user = new UserDto();
        user.setId(userId);
        user.setUsername("user" + userId);
        user.setEmail("user" + userId + "@example.com");

        return ResponseEntity.ok(user);
    }

    /**
     * Create new user with external sync.
     * Pattern: POST endpoint with @RequestBody, feature flags, and external API integration.
     */
    @Operation(
            summary = "Create a new user",
            description = "Creates a new user account and optionally syncs with external user management system"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid user data provided"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "409", description = "User already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/users", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public @ResponseBody ResponseEntity<UserDto> createUser(
            @Parameter(description = "User data to create", required = true)
            @RequestBody UserDto userDto) {

        LOGGER.info("AUTH API: Create user request. Username: {}", userDto.getUsername());

        // Pattern: Controller calls service layer for business logic
        UserDto createdUser = userSyncService.createUserWithSync(userDto);

        LOGGER.info("User created successfully with ID: {}", createdUser.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    /**
     * Update user with external sync.
     * Pattern: PUT endpoint with path variable, request body, and comprehensive error handling.
     */
    @Operation(
            summary = "Update an existing user",
            description = "Updates user information and syncs changes with external systems if configured"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid user data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PutMapping(value = "/users/{userId}", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public @ResponseBody ResponseEntity<UserDto> updateUser(
            @Parameter(description = "User ID to update", required = true)
            @PathVariable("userId") Long userId,
            @Parameter(description = "Updated user data", required = true)
            @RequestBody UserDto userDto) {

        LOGGER.info("AUTH API: Update user request. UserId: {}, Username: {}", userId, userDto.getUsername());

        // Pattern: Controller calls service layer for business logic
        UserDto updatedUser = userSyncService.updateUserWithSync(userId, userDto);

        LOGGER.info("User updated successfully: {}", userId);
        return ResponseEntity.ok(updatedUser);
    }

    /**
     * Delete user.
     * Pattern: DELETE endpoint with proper status codes.
     */
    @Operation(
            summary = "Delete a user",
            description = "Permanently deletes a user account from the system"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @DeleteMapping(value = "/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteUser(
            @Parameter(description = "User ID to delete", required = true)
            @PathVariable("userId") Long userId) {

        LOGGER.info("AUTH API: Delete user request. UserId: {}", userId);

        // Pattern: Controller calls service layer for business logic
        userSyncService.deleteUserWithSync(userId);

        LOGGER.info("User deleted successfully: {}", userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Search users with multiple filters.
     * Pattern: GET endpoint with multiple query parameters and pagination.
     */
    @Operation(
            summary = "Search users by criteria",
            description = "Search and filter users by username, email, or role. All parameters are optional."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Search completed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid search parameters"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/users/search", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Page<UserDto>> searchUsers(
            @Parameter(description = "Username to filter by")
            @RequestParam(required = false) String username,
            @Parameter(description = "Email to filter by")
            @RequestParam(required = false) String email,
            @Parameter(description = "Role to filter by")
            @RequestParam(required = false) String role,
            @Parameter(description = "Pagination parameters")
            @PageableDefault(size = 20) Pageable pageable) {

        LOGGER.info("AUTH API: Search users. Username: {}, Email: {}, Role: {}", username, email, role);

        Page<UserDto> users = authService.filterUsers(username, email, role, pageable);
        LOGGER.info("Search returned {} users", users.getTotalElements());

        return ResponseEntity.ok(users);
    }

    /**
     * Health check endpoint with feature flag status.
     * Pattern: Health check exposing configuration status.
     */
    @Operation(
            summary = "Health check with feature flag status",
            description = "Returns service health status and current feature flag configuration"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Service is healthy"),
            @ApiResponse(responseCode = "503", description = "Service unavailable")
    })
    @GetMapping(value = "/health", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> healthCheck() {
        LOGGER.debug("Health check requested");

        Map<String, Object> healthStatus = new HashMap<>();
        healthStatus.put("status", "UP");
        healthStatus.put("timestamp", LocalDateTime.now());
        healthStatus.put("service", "user-management-service");

        // Feature flags status
        Map<String, Object> featureFlags = new HashMap<>();
        featureFlags.put("bypassPingAuth", Boolean.parseBoolean(bypassPingAuth));
        featureFlags.put("bypassExternalApi", bypassExternalApi);
        healthStatus.put("featureFlags", featureFlags);

        return ResponseEntity.ok(healthStatus);
    }

    /**
     * Sync user with external service manually.
     * Pattern: Endpoint to trigger external sync on demand.
     */
    @Operation(
            summary = "Manually sync user with external service",
            description = "Triggers a manual synchronization of user data with external user management system"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "202", description = "Sync request accepted and processing"),
            @ApiResponse(responseCode = "400", description = "Invalid user ID"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/users/{userId}/sync", produces = "application/json")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<Map<String, String>> syncUserWithExternalService(
            @Parameter(description = "User ID to sync", required = true)
            @PathVariable("userId") Long userId) {

        LOGGER.info("AUTH API: Manual sync request for userId: {}", userId);

        if (bypassExternalApi) {
            LOGGER.warn("External API is bypassed. Sync request ignored for userId: {}", userId);
            Map<String, String> response = new HashMap<>();
            response.put("message", "External API sync is disabled");
            response.put("userId", String.valueOf(userId));
            return ResponseEntity.accepted().body(response);
        }

        // Pattern: Controller calls service layer which handles external API calls
        userSyncService.verifyUserWithExternalSystem(userId);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Sync request accepted");
        response.put("userId", String.valueOf(userId));
        LOGGER.info("Sync request accepted for userId: {}", userId);

        return ResponseEntity.accepted().body(response);
    }
}
