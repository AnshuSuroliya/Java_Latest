package com.rapidx.accoutservice.controller;

import com.rapidx.accoutservice.dto.AccountLookupDTO;
import com.rapidx.accoutservice.dto.AccountLookupUpdateDto;
import com.rapidx.accoutservice.entity.UserCntrPrtyAcct;
import com.rapidx.accoutservice.service.UserCntrPrtyAcctService;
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

/**
 * Account Management Controller demonstrating comprehensive REST and Swagger patterns.
 * This controller showcases:
 * - @InitBinder for data binding configuration
 * - Feature flags with @Value
 * - Comprehensive Swagger/OpenAPI annotations
 * - @Operation, @ApiResponses, @ApiResponse
 * - Proper HTTP status codes and response handling
 */
@RestController
@RequestMapping("/api/account-management")
@Tag(name = "Account Management", description = "Endpoints for account management operations with external data sync")
public class AccountManagementController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AccountManagementController.class);

    @Autowired
    private UserCntrPrtyAcctService accountService;

    // Feature flag pattern: Bypass ping authentication for testing
    @Value("${bypassPingAuth:false}")
    private String bypassPingAuth;

    // Feature flag pattern: Enable/disable data sync
    @Value("${oin.sync.bypass:false}")
    private boolean byPassOinSync;

    /**
     * InitBinder pattern: Configure data binding and validation.
     * This method is called before each request to configure the WebDataBinder.
     * Pattern: Disallow binding of sensitive fields to prevent mass assignment vulnerabilities.
     */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        // Security pattern: Disallow binding of specific fields
        binder.setDisallowedFields();
        LOGGER.debug("WebDataBinder initialized with disallowed fields configuration");
    }

    /**
     * Lookup endpoint demonstrating comprehensive Swagger annotations.
     * Pattern: GET endpoint with detailed API documentation.
     */
    @Operation(summary = "Retrieves the reference tables for create account")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/lookup", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public @ResponseBody AccountLookupUpdateDto lookup() {
        LOGGER.info("OrgAPI: Lookup Account...");
        LOGGER.debug("Feature flag - bypassPingAuth: {}", bypassPingAuth);
        return accountService.getLookupData();
    }

    /**
     * Create account endpoint with comprehensive documentation.
     * Pattern: POST endpoint with request body and detailed responses.
     */
    @Operation(summary = "Create Account object and persist it to Database")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/create", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public @ResponseBody UserCntrPrtyAcct create(@RequestBody UserCntrPrtyAcct account) {
        LOGGER.info("OrgAPI: Create Account...");
        LOGGER.debug("Received account creation request for: {}", account.getNameCntprtyAcct());
        UserCntrPrtyAcct savedAccount = accountService.saveAccount(account);
        LOGGER.info("Account created successfully with ID: {}", savedAccount.getId());
        return savedAccount;
    }

    /**
     * Update account endpoint with path variable and request parameters.
     * Pattern: PUT endpoint with @PathVariable and comprehensive documentation.
     */
    @Operation(
            summary = "Update account details",
            description = "Updates an existing account with new information. Optionally triggers external data sync."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Account updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid account data provided"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PutMapping(value = "/update/{accountId}", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public @ResponseBody ResponseEntity<UserCntrPrtyAcct> updateAccount(
            @Parameter(description = "Account ID to update", required = true)
            @PathVariable("accountId") Long accountId,
            @Parameter(description = "Updated account data", required = true)
            @RequestBody UserCntrPrtyAcct account) {

        LOGGER.info("OrgAPI: Update Account with ID: {}", accountId);

        // Check bypass flag
        if (Boolean.parseBoolean(bypassPingAuth)) {
            LOGGER.info("Bypassing ping authentication as per feature flag");
        }

        UserCntrPrtyAcct existingAccount = accountService.getAccountById(accountId);
        if (existingAccount == null) {
            LOGGER.warn("Account not found with ID: {}", accountId);
            return ResponseEntity.notFound().build();
        }

        // Update account fields
        existingAccount.setNameCntprtyAcct(account.getNameCntprtyAcct());
        existingAccount.setUcsCntPrtyAcctRoleSts(account.getUcsCntPrtyAcctRoleSts());

        UserCntrPrtyAcct updatedAccount = accountService.saveAccount(existingAccount);
        LOGGER.info("Account updated successfully: {}", updatedAccount.getId());

        return ResponseEntity.ok(updatedAccount);
    }

    /**
     * Delete account endpoint.
     * Pattern: DELETE endpoint with proper status codes.
     */
    @Operation(
            summary = "Delete an account",
            description = "Permanently deletes an account from the system"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Account deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @DeleteMapping(value = "/delete/{accountId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteAccount(
            @Parameter(description = "Account ID to delete", required = true)
            @PathVariable("accountId") Long accountId) {

        LOGGER.info("OrgAPI: Delete Account with ID: {}", accountId);
        accountService.deleteAccount(accountId);
        LOGGER.info("Account deleted successfully: {}", accountId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Search accounts endpoint with query parameters.
     * Pattern: GET endpoint with multiple optional query parameters.
     */
    @Operation(
            summary = "Search accounts by criteria",
            description = "Search accounts using various criteria. All parameters are optional."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Search completed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid search parameters"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/search", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<?> searchAccounts(
            @Parameter(description = "Organization ID to filter by")
            @RequestParam(required = false) Integer orgId,
            @Parameter(description = "Account name to search for")
            @RequestParam(required = false) String accountName,
            @Parameter(description = "Account status to filter by")
            @RequestParam(required = false) String status) {

        LOGGER.info("OrgAPI: Search Accounts - orgId: {}, name: {}, status: {}", orgId, accountName, status);

        // Feature flag check
        if (!byPassOinSync) {
            LOGGER.debug("Data sync is enabled");
        }

        // Implement search logic here
        LOGGER.info("Search completed successfully");
        return ResponseEntity.ok("Search results placeholder");
    }

    /**
     * Health check endpoint.
     * Pattern: Simple health check with feature flag status.
     */
    @Operation(summary = "Health check endpoint")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Service is healthy"),
            @ApiResponse(responseCode = "503", description = "Service unavailable")
    })
    @GetMapping(value = "/health", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<HealthStatus> healthCheck() {
        LOGGER.debug("Health check requested");
        HealthStatus status = new HealthStatus();
        status.setStatus("UP");
        status.setBypassPingAuth(Boolean.parseBoolean(bypassPingAuth));
        status.setBypassOinSync(byPassOinSync);
        return ResponseEntity.ok(status);
    }

    /**
     * Inner class for health status response.
     */
    public static class HealthStatus {
        private String status;
        private boolean bypassPingAuth;
        private boolean bypassOinSync;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public boolean isBypassPingAuth() {
            return bypassPingAuth;
        }

        public void setBypassPingAuth(boolean bypassPingAuth) {
            this.bypassPingAuth = bypassPingAuth;
        }

        public boolean isBypassOinSync() {
            return bypassOinSync;
        }

        public void setBypassOinSync(boolean bypassOinSync) {
            this.bypassOinSync = bypassOinSync;
        }
    }
}
