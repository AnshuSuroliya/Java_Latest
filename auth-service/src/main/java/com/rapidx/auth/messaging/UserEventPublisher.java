package com.rapidx.auth.messaging;

import com.rapidx.common.dto.UserEventMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

/**
 * JMS Publisher for User Events - Pub-Sub (Topic) Pattern
 * Publishes user event messages to a topic where multiple subscribers can receive them
 */
@Component
public class UserEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(UserEventPublisher.class);
    private static final String USER_EVENTS_TOPIC = "user.events.topic";

    @Autowired
    private JmsTemplate jmsTopicTemplate;

    /**
     * Publish user event message to topic
     * Pattern: Pub-Sub - All active subscribers will receive this message
     */
    public void publishUserEvent(UserEventMessage message) {
        try {
            log.info("Publishing user event to topic: {} | Event Type: {} | User: {}",
                    USER_EVENTS_TOPIC, message.getEventType(), message.getUsername());

            jmsTopicTemplate.convertAndSend(USER_EVENTS_TOPIC, message);

            log.info("Successfully published user event to topic: {} | Event ID: {}",
                    USER_EVENTS_TOPIC, message.getEventId());
        } catch (Exception e) {
            log.error("Error publishing user event to topic: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to publish user event", e);
        }
    }

    /**
     * Publish user event with custom properties/headers
     */
    public void publishUserEventWithMetadata(UserEventMessage message, String severity) {
        try {
            log.info("Publishing user event with severity {} to topic: {}", severity, USER_EVENTS_TOPIC);

            jmsTopicTemplate.convertAndSend(USER_EVENTS_TOPIC, message, msg -> {
                msg.setStringProperty("severity", severity);
                msg.setStringProperty("source", "auth-service");
                msg.setStringProperty("eventType", message.getEventType());
                return msg;
            });

            log.info("Successfully published user event with metadata to topic: {}", USER_EVENTS_TOPIC);
        } catch (Exception e) {
            log.error("Error publishing user event with metadata: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to publish user event with metadata", e);
        }
    }
}
