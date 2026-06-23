package com.rapidx.audit.messaging;

import com.rapidx.audit.entity.AuditLog;
import com.rapidx.audit.repository.AuditLogRepository;
import com.rapidx.common.dto.AccountEventMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * JMS Consumer for Account Events - Point-to-Point (Queue) Pattern
 * Consumes account event messages from a queue (only one consumer receives each message)
 */
@Component
public class AccountEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AccountEventConsumer.class);

    @Autowired
    private AuditLogRepository auditLogRepository;

    /**
     * Consume account event messages from queue
     * Pattern: Point-to-Point - This consumer competes with other consumers (if any) for messages
     */
    @JmsListener(destination = "account.events.queue", containerFactory = "queueListenerFactory")
    public void consumeAccountEvent(AccountEventMessage message) {
        try {
            log.info("========================================");
            log.info("JMS QUEUE PATTERN: Received account event from queue");
            log.info("Event ID: {}", message.getEventId());
            log.info("Event Type: {}", message.getEventType());
            log.info("Account ID: {}", message.getAccountId());
            log.info("Account Name: {}", message.getAccountName());
            log.info("Organization ID: {}", message.getOrganizationId());
            log.info("Status: {}", message.getStatus());
            log.info("Timestamp: {}", message.getTimestamp());
            log.info("========================================");

            // Store the event in MongoDB audit log
            AuditLog auditLog = new AuditLog();
            auditLog.setAction(message.getEventType());
            auditLog.setUsername(message.getPerformedBy());
            auditLog.setDetails("Account Event: " + message.getDetails() +
                               " | Account: " + message.getAccountName() +
                               " | Org: " + message.getOrganizationId());
            auditLog.setTimestamp(message.getTimestamp());

            auditLogRepository.save(auditLog);
            log.info("Account event successfully persisted to audit log: {}", message.getEventId());

        } catch (Exception e) {
            log.error("Error processing account event from queue: {}", e.getMessage(), e);
            // In production, you might want to send this to a dead letter queue
            throw new RuntimeException("Failed to process account event", e);
        }
    }

    /**
     * Demonstrates message selector pattern - consume only high priority messages
     * Uncomment to enable selective message consumption
     */
    // @JmsListener(
    //     destination = "account.events.queue",
    //     containerFactory = "queueListenerFactory",
    //     selector = "priority = 'HIGH'"
    // )
    // public void consumeHighPriorityAccountEvent(AccountEventMessage message) {
    //     log.info("Received HIGH PRIORITY account event: {}", message.getEventId());
    //     // Handle high priority events differently
    // }
}
