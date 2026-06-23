package com.rapidx.email.controller;

import com.rapidx.email.dto.EmailRequest;
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.util.StringUtils;
import com.rapidx.common.util.DateUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@Slf4j
public class EmailNotificationController {

    @PostMapping("/email")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendEmail(@RequestBody EmailRequest request) {
        log.info("Email Notification Service: Received request to send email.");

        // Using common-lib: StringUtils for email validation
        if (!StringUtils.isValidEmail(request.getRecipient())) {
            throw new IllegalArgumentException("Invalid email address format: " + request.getRecipient());
        }

        // Using common-lib: StringUtils for validation
        if (StringUtils.isEmpty(request.getSubject())) {
            throw new IllegalArgumentException("Email subject cannot be empty");
        }

        log.info("To: {}", request.getRecipient());
        log.info("Subject: {}", request.getSubject());
        log.info("Body: {}", StringUtils.truncate(request.getBody(), 50)); // Truncate for logging

        // Simulating email dispatch logic
        log.info("Email successfully dispatched to {}", request.getRecipient());

        // Using common-lib: ApiResponse for consistent response format
        Map<String, Object> emailDetails = new HashMap<>();
        emailDetails.put("recipient", request.getRecipient());
        emailDetails.put("subject", request.getSubject());
        emailDetails.put("sentAt", DateUtils.toIsoString(DateUtils.now()));
        emailDetails.put("status", "SENT");

        return ResponseEntity.ok(
            ApiResponse.success("Email successfully sent to " + request.getRecipient(), emailDetails)
        );
    }
}
