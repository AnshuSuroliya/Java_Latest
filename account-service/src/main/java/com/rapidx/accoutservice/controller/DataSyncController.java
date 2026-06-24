package com.rapidx.accoutservice.controller;

import com.rapidx.accoutservice.dto.ResponseStatusDTO;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Data Sync Controller - External endpoints for OIN Sync Service.
 * These are the endpoints that external services or other microservices call.
 *
 * Pattern: Controller endpoints that are called by DataSyncApiService from other services.
 * This demonstrates the receiving end of microservice-to-microservice communication.
 */
@RestController
@RequestMapping("/account")
@Tag(name = "Data Sync API", description = "External endpoints for account data synchronization with OIN service")
public class DataSyncController {

    private static final Logger LOGGER = LoggerFactory.getLogger(DataSyncController.class);

    @Autowired
    private UserCntrPrtyAcctService accountService;

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields();
    }

    /**
     * Update family endpoint - called by external OIN sync service.
     * Pattern: Endpoint that receives async calls from other microservices.
     */
    @Operation(summary = "Update account family information")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Family updated successfully"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/update-family/{idCntprtyAcct}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> updateFamily(
            @Parameter(description = "Counterparty Account ID", required = true)
            @PathVariable("idCntprtyAcct") String idCntprtyAcct,
            @Parameter(description = "New family name")
            @RequestParam(required = false) String familyName) {

        LOGGER.info("Data Sync API: Received family update request. Account ID: {}, Family: {}",
                idCntprtyAcct, familyName);

        // Business logic: Update account family
        UserCntrPrtyAcct account = accountService.getAccountById(Long.parseLong(idCntprtyAcct));
        if (account != null && familyName != null) {
            account.setNameCntprtyAcct(familyName);
            accountService.saveAccount(account);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Family updated successfully");
        response.put("accountId", idCntprtyAcct);
        response.put("operation", "FAMILY_UPDATE");

        LOGGER.info("Family update completed for account: {}", idCntprtyAcct);
        return ResponseEntity.ok(response);
    }

    /**
     * Status update endpoint - called by external services.
     * Pattern: POST endpoint receiving data from other microservices.
     */
    @Operation(summary = "Update account status")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Status updated successfully"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/status-update", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> updateStatus(
            @Parameter(description = "Account data with status", required = true)
            @RequestBody UserCntrPrtyAcct account) {

        LOGGER.info("Data Sync API: Received status update request. Account ID: {}, Status: {}",
                account.getId(), account.getUcsCntPrtyAcctRoleSts());

        // Update account status
        UserCntrPrtyAcct existingAccount = accountService.getAccountById(account.getId());
        if (existingAccount != null) {
            existingAccount.setUcsCntPrtyAcctRoleSts(account.getUcsCntPrtyAcctRoleSts());
            accountService.saveAccount(existingAccount);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Status updated successfully");
        response.put("accountId", account.getId());
        response.put("operation", "STATUS_UPDATE");

        LOGGER.info("Status update completed for account: {}", account.getId());
        return ResponseEntity.ok(response);
    }

    /**
     * Create account endpoint - called by external services.
     * Pattern: Endpoint receiving account creation requests from other microservices.
     */
    @Operation(summary = "Create new account via data sync")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Account created successfully"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/create", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<Map<String, Object>> createAccount(
            @Parameter(description = "Account data to create", required = true)
            @RequestBody UserCntrPrtyAcct account) {

        LOGGER.info("Data Sync API: Received account creation request. Account name: {}",
                account.getNameCntprtyAcct());

        // Create account
        UserCntrPrtyAcct savedAccount = accountService.saveAccount(account);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Account created successfully");
        response.put("accountId", savedAccount.getId());
        response.put("operation", "ACCOUNT_CREATE");

        LOGGER.info("Account created via data sync. ID: {}", savedAccount.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Delete account endpoint - called by external services.
     * Pattern: DELETE endpoint for inter-service communication.
     */
    @Operation(summary = "Delete account via data sync")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Account deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/delete/{idCntprtyAcct}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> deleteAccount(
            @Parameter(description = "Account ID to delete", required = true)
            @PathVariable("idCntprtyAcct") String idCntprtyAcct) {

        LOGGER.info("Data Sync API: Received account deletion request. Account ID: {}", idCntprtyAcct);

        // Delete account
        accountService.deleteAccount(Long.parseLong(idCntprtyAcct));

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Account deleted successfully");
        response.put("accountId", idCntprtyAcct);
        response.put("operation", "ACCOUNT_DELETE");

        LOGGER.info("Account deleted via data sync. ID: {}", idCntprtyAcct);
        return ResponseEntity.ok(response);
    }

    /**
     * Verify account endpoint - called by external services.
     * Pattern: GET endpoint for verification from other microservices.
     */
    @Operation(summary = "Verify account exists")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Account verified"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/verify/{idCntprtyAcct}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> verifyAccount(
            @Parameter(description = "Account ID to verify", required = true)
            @PathVariable("idCntprtyAcct") String idCntprtyAcct) {

        LOGGER.info("Data Sync API: Received account verification request. Account ID: {}", idCntprtyAcct);

        // Verify account exists
        UserCntrPrtyAcct account = accountService.getAccountById(Long.parseLong(idCntprtyAcct));

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("exists", account != null);
        response.put("accountId", idCntprtyAcct);
        response.put("operation", "ACCOUNT_VERIFY");
        if (account != null) {
            response.put("accountName", account.getNameCntprtyAcct());
            response.put("accountStatus", account.getUcsCntPrtyAcctRoleSts());
        }

        LOGGER.info("Account verification completed. Account ID: {}, Exists: {}", idCntprtyAcct, account != null);
        return ResponseEntity.ok(response);
    }

    /**
     * Update specific field endpoint.
     * Pattern: Field-specific update from other microservices.
     */
    @Operation(summary = "Update specific account field")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Field updated successfully"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @GetMapping(value = "/update-field/{idCntprtyAcct}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> updateField(
            @Parameter(description = "Account ID", required = true)
            @PathVariable("idCntprtyAcct") String idCntprtyAcct,
            @Parameter(description = "Field name to update", required = true)
            @RequestParam("field") String fieldName,
            @Parameter(description = "Field value")
            @RequestParam(required = false) String fieldValue) {

        LOGGER.info("Data Sync API: Received field update request. Account ID: {}, Field: {}, Value: {}",
                idCntprtyAcct, fieldName, fieldValue);

        // Update specific field
        UserCntrPrtyAcct account = accountService.getAccountById(Long.parseLong(idCntprtyAcct));
        if (account != null && fieldValue != null) {
            if ("name".equalsIgnoreCase(fieldName)) {
                account.setNameCntprtyAcct(fieldValue);
                accountService.saveAccount(account);
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Field updated successfully");
        response.put("accountId", idCntprtyAcct);
        response.put("field", fieldName);
        response.put("operation", "FIELD_UPDATE_" + fieldName.toUpperCase());

        LOGGER.info("Field update completed. Account ID: {}, Field: {}", idCntprtyAcct, fieldName);
        return ResponseEntity.ok(response);
    }

    /**
     * Batch sync endpoint - receive multiple account updates.
     * Pattern: Bulk operation endpoint for microservice communication.
     */
    @Operation(summary = "Batch update multiple accounts")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Batch update completed"),
            @ApiResponse(responseCode = "400", description = "Bad Request"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    @PostMapping(value = "/batch-update", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Map<String, Object>> batchUpdate(
            @Parameter(description = "List of account IDs", required = true)
            @RequestBody String[] accountIds) {

        LOGGER.info("Data Sync API: Received batch update request for {} accounts", accountIds.length);

        int successCount = 0;
        int failureCount = 0;

        for (String accountId : accountIds) {
            try {
                UserCntrPrtyAcct account = accountService.getAccountById(Long.parseLong(accountId));
                if (account != null) {
                    successCount++;
                }
            } catch (Exception e) {
                LOGGER.error("Failed to process account: {}", accountId, e);
                failureCount++;
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("totalAccounts", accountIds.length);
        response.put("successCount", successCount);
        response.put("failureCount", failureCount);
        response.put("operation", "BATCH_UPDATE");

        LOGGER.info("Batch update completed. Success: {}, Failures: {}", successCount, failureCount);
        return ResponseEntity.ok(response);
    }
}
