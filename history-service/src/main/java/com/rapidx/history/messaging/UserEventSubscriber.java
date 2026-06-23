package com.rapidx.history.messaging;

import com.rapidx.common.dto.UserEventMessage;
import com.rapidx.history.entity.HistoryRecord;
import com.rapidx.history.repository.HistoryRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * JMS Subscriber for User Events in History Service - Pub-Sub (Topic) Pattern
 * Subscribes to user event messages to track historical user activities
 */
@Component
public class UserEventSubscriber {

    private static final Logger log = LoggerFactory.getLogger(UserEventSubscriber.class);

    @Autowired
    private HistoryRecordRepository historyRecordRepository;

    /**
     * Subscribe to user event messages from topic and store history
     * Pattern: Pub-Sub - Multiple services receive the same message independently
     */
    @JmsListener(destination = "user.events.topic", containerFactory = "topicListenerFactory")
    public void subscribeToUserEvents(UserEventMessage message) {
        try {
            log.info("========================================");
            log.info("JMS TOPIC PATTERN (HISTORY): Received user event from topic");
            log.info("Event ID: {}", message.getEventId());
            log.info("Event Type: {}", message.getEventType());
            log.info("User ID: {}", message.getUserId());
            log.info("Username: {}", message.getUsername());
            log.info("Timestamp: {}", message.getTimestamp());
            log.info("========================================");

            // Store the event in DB2 history database
            HistoryRecord historyRecord = new HistoryRecord();
            historyRecord.setEventType(message.getEventType());

            // Create detailed payload
            String payload = String.format(
                    "{\"userId\": %d, \"username\": \"%s\", \"email\": \"%s\", \"roles\": %s, \"ipAddress\": \"%s\", \"details\": \"%s\"}",
                    message.getUserId(),
                    message.getUsername(),
                    message.getEmail(),
                    message.getRoles() != null ? "\"" + String.join(",", message.getRoles()) + "\"" : "[]",
                    message.getIpAddress(),
                    message.getDetails()
            );
            historyRecord.setPayload(payload);
            historyRecord.setCreatedAt(message.getTimestamp());

            historyRecordRepository.save(historyRecord);
            log.info("[HISTORY SERVICE] User event successfully persisted to history DB2 database: {}", message.getEventId());

        } catch (Exception e) {
            log.error("[HISTORY SERVICE] Error processing user event from topic: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process user event in history service", e);
        }
    }
}
