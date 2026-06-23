package com.rapidx.email.messaging;

import com.rapidx.common.dto.UserEventMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * JMS Subscriber for User Events in Email Service - Pub-Sub (Topic) Pattern
 * Subscribes to user event messages to send email notifications
 */
@Component
public class UserEventSubscriber {

    private static final Logger log = LoggerFactory.getLogger(UserEventSubscriber.class);

    /**
     * Subscribe to user event messages from topic and send emails
     * Pattern: Pub-Sub - Multiple services receive the same message independently
     */
    @JmsListener(destination = "user.events.topic", containerFactory = "topicListenerFactory")
    public void subscribeToUserEvents(UserEventMessage message) {
        try {
            log.info("========================================");
            log.info("JMS TOPIC PATTERN (EMAIL): Received user event from topic");
            log.info("Event ID: {}", message.getEventId());
            log.info("Event Type: {}", message.getEventType());
            log.info("Username: {}", message.getUsername());
            log.info("Email: {}", message.getEmail());
            log.info("========================================");

            // Simulate sending email notifications based on event type
            String emailSubject = "";
            String emailBody = "";

            switch (message.getEventType()) {
                case "USER_REGISTERED":
                    emailSubject = "Welcome to RapidX!";
                    emailBody = String.format("Hello %s, your account has been successfully created. " +
                            "You can now log in with your credentials.", message.getUsername());
                    break;
                case "USER_LOGIN":
                    emailSubject = "Login Notification";
                    emailBody = String.format("Hello %s, you have successfully logged in at %s from IP: %s",
                            message.getUsername(), message.getTimestamp(), message.getIpAddress());
                    break;
                default:
                    emailSubject = "Account Activity Notification";
                    emailBody = String.format("Hello %s, activity detected on your account: %s",
                            message.getUsername(), message.getDetails());
            }

            log.info("[EMAIL SERVICE] Sending email notification:");
            log.info("  To: {}", message.getEmail());
            log.info("  Subject: {}", emailSubject);
            log.info("  Body: {}", emailBody);
            log.info("[EMAIL SERVICE] Email notification sent successfully for event: {}", message.getEventId());

        } catch (Exception e) {
            log.error("[EMAIL SERVICE] Error processing user event from topic: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process user event in email service", e);
        }
    }
}
