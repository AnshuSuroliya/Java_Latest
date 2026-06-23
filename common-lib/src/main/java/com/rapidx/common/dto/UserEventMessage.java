package com.rapidx.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for User Event Messages broadcast via JMS Topic (Pub-Sub Pattern)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEventMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private String eventId;
    private String eventType;  // USER_REGISTERED, USER_LOGIN, USER_LOGOUT, USER_UPDATED
    private Long userId;
    private String username;
    private String email;
    private List<String> roles;
    private LocalDateTime timestamp;
    private String ipAddress;
    private String details;
}
