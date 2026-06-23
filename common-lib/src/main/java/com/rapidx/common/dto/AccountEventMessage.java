package com.rapidx.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * DTO for Account Event Messages sent via JMS Queue (Point-to-Point Pattern)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountEventMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private String eventId;
    private String eventType;  // CREATE, UPDATE, DELETE
    private Long accountId;
    private String accountName;
    private String organizationId;
    private String status;
    private String performedBy;
    private LocalDateTime timestamp;
    private String details;
}
