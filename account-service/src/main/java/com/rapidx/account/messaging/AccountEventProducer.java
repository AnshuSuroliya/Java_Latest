package com.rapidx.account.messaging;

import com.rapidx.common.dto.AccountEventMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

/**
 * JMS Producer for Account Events - Point-to-Point (Queue) Pattern
 * Sends account event messages to a specific queue where only one consumer will receive each message
 */
@Component
public class AccountEventProducer {

    private static final Logger log = LoggerFactory.getLogger(AccountEventProducer.class);
    private static final String ACCOUNT_QUEUE = "account.events.queue";

    @Autowired
    private JmsTemplate jmsTemplate;

    /**
     * Send account event message to queue
     * Pattern: Point-to-Point - Only one consumer will receive this message
     */
    public void sendAccountEvent(AccountEventMessage message) {
        try {
            log.info("Sending account event to queue: {} | Event Type: {} | Account ID: {}",
                    ACCOUNT_QUEUE, message.getEventType(), message.getAccountId());

            jmsTemplate.convertAndSend(ACCOUNT_QUEUE, message);

            log.info("Successfully sent account event to queue: {}", ACCOUNT_QUEUE);
        } catch (Exception e) {
            log.error("Error sending account event to queue: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to send account event", e);
        }
    }

    /**
     * Send account event with custom properties/headers
     */
    public void sendAccountEventWithProperties(AccountEventMessage message, String priority) {
        try {
            log.info("Sending account event with priority {} to queue: {}", priority, ACCOUNT_QUEUE);

            jmsTemplate.convertAndSend(ACCOUNT_QUEUE, message, msg -> {
                msg.setStringProperty("priority", priority);
                msg.setStringProperty("source", "account-service");
                return msg;
            });

            log.info("Successfully sent account event with properties to queue: {}", ACCOUNT_QUEUE);
        } catch (Exception e) {
            log.error("Error sending account event with properties: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to send account event with properties", e);
        }
    }
}
