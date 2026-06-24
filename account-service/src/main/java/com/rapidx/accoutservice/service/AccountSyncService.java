package com.rapidx.accoutservice.service;

import com.rapidx.accoutservice.entity.UserCntrPrtyAcct;
import com.rapidx.accoutservice.repository.UserCntrPrtyAcctRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Business logic service for account synchronization with external OIN data sync service.
 * Pattern: Service layer that orchestrates business logic and delegates external API calls.
 * This demonstrates proper separation of concerns:
 * - Business logic and database operations in this service
 * - External API calls delegated to DataSyncApiService
 */
@Service
public class AccountSyncService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AccountSyncService.class);

    @Autowired
    private DataSyncApiService dataSyncApiService;

    @Autowired
    private UserCntrPrtyAcctRepository userCntrPrtyAcctRepository;

    @Value("${data.sync.service.url:http://localhost:8090}")
    private String dataSyncServiceURL;

    /**
     * Update OIN database for family update operation.
     * Pattern: Business logic method that checks database before calling external API.
     *
     * @param idCntprtyAcct Counterparty Account ID
     */
    public void updateOinDatabaseOrFamilyUpdate(String idCntprtyAcct) {
        LOGGER.info("AccountSyncService: Checking if account exists before family update. ID: {}", idCntprtyAcct);

        // Business logic: Check if entity exists in database
        if (userCntrPrtyAcctRepository.existsById(Long.parseLong(idCntprtyAcct))) {
            LOGGER.info("Account exists. Triggering external data sync for family update. ID: {}", idCntprtyAcct);

            // Call external data sync service asynchronously
            dataSyncApiService.get(
                    dataSyncServiceURL + "/account/update-family/" + idCntprtyAcct,
                    idCntprtyAcct,
                    "FAMILY_UPDATE",
                    String.class
            );

            LOGGER.info("Family update sync triggered for account ID: {}", idCntprtyAcct);
        } else {
            LOGGER.warn("Account not found. Skipping family update sync for ID: {}", idCntprtyAcct);
        }
    }

    /**
     * Update account status and sync with OIN.
     * Pattern: Business logic with database update followed by external sync.
     *
     * @param idCntprtyAcct Account ID
     * @param newStatus New status value
     */
    public void updateAccountStatusWithSync(String idCntprtyAcct, String newStatus) {
        LOGGER.info("AccountSyncService: Updating account status. ID: {}, New Status: {}", idCntprtyAcct, newStatus);

        Long accountId = Long.parseLong(idCntprtyAcct);

        // Business logic: Find and update account
        UserCntrPrtyAcct account = userCntrPrtyAcctRepository.findById(accountId).orElse(null);
        if (account != null) {
            // Update status locally
            account.setUcsCntPrtyAcctRoleSts(newStatus);
            userCntrPrtyAcctRepository.save(account);
            LOGGER.info("Account status updated locally: {}", accountId);

            // Sync with external service
            dataSyncApiService.post(
                    dataSyncServiceURL + "/account/status-update",
                    account,
                    idCntprtyAcct,
                    "STATUS_UPDATE",
                    String.class
            );

            LOGGER.info("Status update sync triggered for account ID: {}", idCntprtyAcct);
        } else {
            LOGGER.warn("Account not found for status update: {}", idCntprtyAcct);
        }
    }

    /**
     * Create account and sync with OIN service.
     * Pattern: Business logic that persists data locally then syncs externally.
     *
     * @param account Account entity to create
     */
    public void createAccountWithSync(UserCntrPrtyAcct account) {
        LOGGER.info("AccountSyncService: Creating account and syncing with OIN. Account name: {}",
                account.getNameCntprtyAcct());

        // Business logic: Save account to database
        UserCntrPrtyAcct savedAccount = userCntrPrtyAcctRepository.save(account);
        LOGGER.info("Account created locally with ID: {}", savedAccount.getId());

        // Sync with external OIN service
        dataSyncApiService.post(
                dataSyncServiceURL + "/account/create",
                savedAccount,
                savedAccount.getId(),
                "ACCOUNT_CREATE",
                String.class
        );

        LOGGER.info("Account creation sync triggered for ID: {}", savedAccount.getId());
    }

    /**
     * Delete account and notify OIN service.
     * Pattern: Business logic with post-deletion external notification.
     *
     * @param idCntprtyAcct Account ID to delete
     */
    public void deleteAccountWithSync(String idCntprtyAcct) {
        LOGGER.info("AccountSyncService: Deleting account and notifying OIN. ID: {}", idCntprtyAcct);

        Long accountId = Long.parseLong(idCntprtyAcct);

        // Business logic: Check if account exists before deletion
        if (userCntrPrtyAcctRepository.existsById(accountId)) {
            // Delete from database
            userCntrPrtyAcctRepository.deleteById(accountId);
            LOGGER.info("Account deleted locally: {}", accountId);

            // Notify external service
            dataSyncApiService.post(
                    dataSyncServiceURL + "/account/delete/" + idCntprtyAcct,
                    null,
                    idCntprtyAcct,
                    "ACCOUNT_DELETE",
                    String.class
            );

            LOGGER.info("Account deletion notification sent to OIN for ID: {}", idCntprtyAcct);
        } else {
            LOGGER.warn("Account not found for deletion: {}", idCntprtyAcct);
        }
    }

    /**
     * Sync account with OIN service for verification.
     * Pattern: Business logic that triggers external verification.
     *
     * @param idCntprtyAcct Account ID to verify
     */
    public void verifyAccountWithOin(String idCntprtyAcct) {
        LOGGER.info("AccountSyncService: Verifying account with OIN. ID: {}", idCntprtyAcct);

        Long accountId = Long.parseLong(idCntprtyAcct);

        // Business logic: Check if account exists
        if (userCntrPrtyAcctRepository.existsById(accountId)) {
            // Trigger verification with external service
            dataSyncApiService.get(
                    dataSyncServiceURL + "/account/verify/" + idCntprtyAcct,
                    idCntprtyAcct,
                    "ACCOUNT_VERIFY",
                    String.class
            );

            LOGGER.info("Account verification triggered for ID: {}", idCntprtyAcct);
        } else {
            LOGGER.warn("Account not found for verification: {}", idCntprtyAcct);
        }
    }

    /**
     * Bulk sync accounts with OIN service.
     * Pattern: Business logic that processes multiple accounts.
     *
     * @param accountIds Array of account IDs to sync
     */
    public void bulkSyncAccounts(String[] accountIds) {
        LOGGER.info("AccountSyncService: Bulk syncing {} accounts with OIN", accountIds.length);

        int successCount = 0;
        int failureCount = 0;

        for (String accountId : accountIds) {
            try {
                updateOinDatabaseOrFamilyUpdate(accountId);
                successCount++;
            } catch (Exception e) {
                LOGGER.error("Failed to sync account {}: {}", accountId, e.getMessage());
                failureCount++;
            }
        }

        LOGGER.info("Bulk sync completed. Success: {}, Failures: {}", successCount, failureCount);
    }

    /**
     * Update account details and sync specific fields with OIN.
     * Pattern: Selective field synchronization based on business rules.
     *
     * @param idCntprtyAcct Account ID
     * @param fieldName Field name to update
     * @param fieldValue New field value
     */
    public void updateAccountFieldWithSync(String idCntprtyAcct, String fieldName, String fieldValue) {
        LOGGER.info("AccountSyncService: Updating account field. ID: {}, Field: {}, Value: {}",
                idCntprtyAcct, fieldName, fieldValue);

        Long accountId = Long.parseLong(idCntprtyAcct);

        // Business logic: Update specific field based on field name
        UserCntrPrtyAcct account = userCntrPrtyAcctRepository.findById(accountId).orElse(null);
        if (account != null) {
            // Update field (simplified example)
            if ("name".equalsIgnoreCase(fieldName)) {
                account.setNameCntprtyAcct(fieldValue);
                userCntrPrtyAcctRepository.save(account);
            }

            // Sync with OIN based on field type
            String operation = "FIELD_UPDATE_" + fieldName.toUpperCase();
            dataSyncApiService.get(
                    dataSyncServiceURL + "/account/update-field/" + idCntprtyAcct + "?field=" + fieldName,
                    idCntprtyAcct,
                    operation,
                    String.class
            );

            LOGGER.info("Field update sync triggered for account ID: {}", idCntprtyAcct);
        } else {
            LOGGER.warn("Account not found for field update: {}", idCntprtyAcct);
        }
    }
}
