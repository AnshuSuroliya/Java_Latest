package com.rapidx.audit.messaging;

import com.rapidx.audit.entity.AuditLog;
import com.rapidx.audit.repository.AuditLogRepository;
import com.rapidx.common.dto.UserEventMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * JMS Subscriber for User Events - Pub-Sub (Topic) Pattern
 * Subscribes to user event messages from a topic (all subscribers receive all messages)
 */
@Component
public class UserEventSubscriber {

    private static final Logger log = LoggerFactory.getLogger(UserEventSubscriber.class);

    @Autowired
    private AuditLogRepository auditLogRepository;

    /**
     * Subscribe to user event messages from topic
     * Pattern: Pub-Sub - This subscriber and all other subscribers will receive all messages
     */
    @JmsListener(destination = "user.events.topic", containerFactory = "topicListenerFactory")
    public void subscribeToUserEvents(UserEventMessage message) {
        try {
            log.info("========================================");
            log.info("JMS TOPIC PATTERN (AUDIT): Received user event from topic");
            log.info("Event ID: {}", message.getEventId());
            log.info("Event Type: {}", message.getEventType());
            log.info("User ID: {}", message.getUserId());
            log.info("Username: {}", message.getUsername());
            log.info("Email: {}", message.getEmail());
            log.info("Roles: {}", message.getRoles());
            log.info("Timestamp: {}", message.getTimestamp());
            log.info("========================================");

            // Store the event in MongoDB audit log
            AuditLog auditLog = new AuditLog();
            auditLog.setAction(message.getEventType());
            auditLog.setUsername(message.getUsername());
            auditLog.setDetails("User Event: " + message.getDetails() +
                               " | Email: " + message.getEmail() +
                               " | Roles: " + String.join(", ", message.getRoles()) +
                               " | IP: " + message.getIpAddress());
            auditLog.setTimestamp(message.getTimestamp());

            auditLogRepository.save(auditLog);
            log.info("[AUDIT SERVICE] User event successfully persisted to audit log: {}", message.getEventId());

        } catch (Exception e) {
            log.error("[AUDIT SERVICE] Error processing user event from topic: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process user event in audit service", e);
        }
    }
}
