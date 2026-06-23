# Common Library Usage Across Microservices

This document demonstrates how the `common-lib` module is integrated and used across all microservices.

---

## 📚 Common Library Components

The `common-lib` provides the following reusable components:

### DTOs (Data Transfer Objects)
- `ApiResponse<T>` - Standardized API response wrapper
- `ErrorResponse` - Standardized error response format
- `PageResponse<T>` - Paginated response wrapper
- `AccountEventMessage` - JMS queue message DTO
- `UserEventMessage` - JMS topic message DTO

### Utilities
- `DateUtils` - Date/time operations and formatting
- `StringUtils` - String validation and manipulation
- `JsonUtils` - JSON serialization/deserialization

### Exceptions
- `BusinessException` - Business logic errors
- `ResourceNotFoundException` - 404 errors
- `ValidationException` - Input validation errors
- `ServiceUnavailableException` - Service unavailability errors
- `CommonExceptionHandler` - Global exception handling

### Security
- `JwtUtil` - JWT token generation and validation
- `SecurityConstants` - Security-related constants
- `RequestContext` - Thread-local request context

---

## 🔧 Usage by Service

### 1. **audit-service** 📊

**File:** `audit-service/src/main/java/com/rapidx/audit/controller/AuditLogController.java`

**Common-lib Usage:**
```java
// DTOs
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.dto.PageResponse;

// Exceptions
import com.rapidx.common.exception.ResourceNotFoundException;

// Utilities
import com.rapidx.common.util.DateUtils;
import com.rapidx.common.util.StringUtils;
```

**Real Examples:**

1. **DateUtils for timestamp handling:**
```java
@PostMapping
public ResponseEntity<ApiResponse<AuditLog>> createAuditLog(@RequestBody AuditLog auditLog) {
    if (auditLog.getTimestamp() == null) {
        auditLog.setTimestamp(DateUtils.now());  // Using common-lib
    }
    // ...
}
```

2. **StringUtils for validation:**
```java
if (StringUtils.isEmpty(auditLog.getAction())) {
    throw new IllegalArgumentException("Action cannot be empty");
}
```

3. **ApiResponse for consistent responses:**
```java
return new ResponseEntity<>(
    ApiResponse.success("Audit log created successfully", saved),
    HttpStatus.CREATED
);
```

4. **PageResponse for pagination:**
```java
PageResponse<AuditLog> pageResponse = PageResponse.<AuditLog>builder()
    .content(logs.getContent())
    .pageNumber(logs.getNumber())
    .pageSize(logs.getSize())
    .totalElements(logs.getTotalElements())
    .totalPages(logs.getTotalPages())
    .first(logs.isFirst())
    .last(logs.isLast())
    .build();
```

5. **ResourceNotFoundException for error handling:**
```java
@GetMapping("/{id}")
public ResponseEntity<ApiResponse<AuditLog>> getAuditLogById(@PathVariable String id) {
    AuditLog log = auditLogRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("AuditLog", "id", id));
    return ResponseEntity.ok(ApiResponse.success("Audit log found", log));
}
```

---

### 2. **history-service** 📜

**File:** `history-service/src/main/java/com/rapidx/history/controller/HistoryRecordController.java`

**Common-lib Usage:**
```java
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.util.DateUtils;
import com.rapidx.common.util.JsonUtils;
import com.rapidx.common.util.StringUtils;
```

**Real Examples:**

1. **DateUtils.nowUtc() for UTC timestamps:**
```java
if (record.getCreatedAt() == null) {
    record.setCreatedAt(DateUtils.nowUtc());
}
```

2. **JsonUtils for JSON validation:**
```java
if (StringUtils.isNotEmpty(record.getPayload())) {
    try {
        JsonUtils.fromJson(record.getPayload(), Object.class);
        log.info("Payload validated: {}", StringUtils.truncate(record.getPayload(), 100));
    } catch (Exception e) {
        throw new IllegalArgumentException("Payload must be valid JSON format");
    }
}
```

3. **StringUtils.truncate() for logging:**
```java
log.info("Payload validated: {}", StringUtils.truncate(record.getPayload(), 100));
```

4. **DateUtils.toDateTimeString() for formatted dates:**
```java
return new ResponseEntity<>(
    ApiResponse.success(
        "History record created at " + DateUtils.toDateTimeString(saved.getCreatedAt()),
        saved
    ),
    HttpStatus.CREATED
);
```

---

### 3. **email-service** 📧

**File:** `email-service/src/main/java/com/rapidx/email/controller/EmailNotificationController.java`

**Common-lib Usage:**
```java
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.util.StringUtils;
import com.rapidx.common.util.DateUtils;
```

**Real Examples:**

1. **StringUtils.isValidEmail() for email validation:**
```java
if (!StringUtils.isValidEmail(request.getRecipient())) {
    throw new IllegalArgumentException("Invalid email address format: " + request.getRecipient());
}
```

2. **StringUtils.isEmpty() for null/empty checks:**
```java
if (StringUtils.isEmpty(request.getSubject())) {
    throw new IllegalArgumentException("Email subject cannot be empty");
}
```

3. **StringUtils.truncate() for safe logging:**
```java
log.info("Body: {}", StringUtils.truncate(request.getBody(), 50));
```

4. **DateUtils.toIsoString() for ISO-8601 timestamps:**
```java
Map<String, Object> emailDetails = new HashMap<>();
emailDetails.put("recipient", request.getRecipient());
emailDetails.put("subject", request.getSubject());
emailDetails.put("sentAt", DateUtils.toIsoString(DateUtils.now()));
emailDetails.put("status", "SENT");
```

---

### 4. **aggregator-service** 🔄

**File:** `aggregator-service/src/main/java/com/rapidx/aggregator/controller/AggregatorController.java`

**Common-lib Usage:**
```java
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.util.StringUtils;
```

**Real Examples:**

1. **StringUtils validation in login:**
```java
@PostMapping("/login")
public ResponseEntity<ApiResponse<LoginResponseDto>> login(@RequestBody LoginRequestDto loginRequest) {
    if (StringUtils.isEmpty(loginRequest.getUsername())) {
        throw new IllegalArgumentException("Username cannot be empty");
    }
    if (StringUtils.isEmpty(loginRequest.getPassword())) {
        throw new IllegalArgumentException("Password cannot be empty");
    }
    // ...
    return ResponseEntity.ok(ApiResponse.success("Login successful", response));
}
```

2. **StringUtils.isValidEmail() in registration:**
```java
@PostMapping("/register")
public ResponseEntity<ApiResponse<UserDto>> register(@RequestBody RegisterRequestDto registerRequest) {
    if (StringUtils.isEmpty(registerRequest.getUsername())) {
        throw new IllegalArgumentException("Username cannot be empty");
    }
    if (StringUtils.isEmpty(registerRequest.getEmail()) ||
        !StringUtils.isValidEmail(registerRequest.getEmail())) {
        throw new IllegalArgumentException("Valid email is required");
    }
    // ...
}
```

---

### 5. **account-service** 💼

**File:** `account-service/src/main/java/com/rapidx/accoutservice/controller/UserCntrPrtyAcctController.java`

**Common-lib Usage:**
```java
import com.rapidx.common.dto.AccountEventMessage;
```

**Real Examples:**

1. **Using AccountEventMessage DTO for JMS messaging:**
```java
AccountEventMessage eventMessage = AccountEventMessage.builder()
    .eventId(UUID.randomUUID().toString())
    .eventType("ACCOUNT_CREATED")
    .accountId(saved.getId())
    .accountName(saved.getNameCntprtyAcct())
    .organizationId(String.valueOf(saved.getIdOrgtn()))
    .status(saved.getUcsCntPrtyAcctRoleSts())
    .performedBy("system")
    .timestamp(LocalDateTime.now())
    .details("New account created via account-service")
    .build();

accountEventProducer.sendAccountEvent(eventMessage);
```

---

### 6. **auth-service** 🔐

**File:** `auth-service/src/main/java/com/rapidx/auth/service/AuthServiceImpl.java`

**Common-lib Usage:**
```java
import com.rapidx.common.dto.UserEventMessage;
```

**Real Examples:**

1. **Using UserEventMessage DTO for JMS topic publishing:**
```java
// On user registration
UserEventMessage eventMessage = UserEventMessage.builder()
    .eventId(UUID.randomUUID().toString())
    .eventType("USER_REGISTERED")
    .userId(savedUser.getId())
    .username(savedUser.getUsername())
    .email(savedUser.getEmail())
    .roles(roleNames)
    .timestamp(LocalDateTime.now())
    .ipAddress("unknown")
    .details("New user registered in the system")
    .build();

userEventPublisher.publishUserEvent(eventMessage);
```

2. **On user login:**
```java
UserEventMessage eventMessage = UserEventMessage.builder()
    .eventId(UUID.randomUUID().toString())
    .eventType("USER_LOGIN")
    .userId(user.getId())
    .username(user.getUsername())
    .email(user.getEmail())
    .roles(roles)
    .timestamp(LocalDateTime.now())
    .ipAddress("unknown")
    .details("User logged in successfully")
    .build();

userEventPublisher.publishUserEvent(eventMessage);
```

---

## 📊 Usage Statistics

| Service | DTOs Used | Utilities Used | Exceptions Used | Primary Use Cases |
|---------|-----------|----------------|-----------------|-------------------|
| **audit-service** | ApiResponse, PageResponse, AccountEventMessage | DateUtils, StringUtils | ResourceNotFoundException | Response formatting, validation, error handling, JMS consumption |
| **history-service** | ApiResponse, UserEventMessage | DateUtils, JsonUtils, StringUtils | - | JSON validation, date formatting, JMS consumption |
| **email-service** | ApiResponse, UserEventMessage | DateUtils, StringUtils | - | Email validation, string truncation, JMS consumption |
| **aggregator-service** | ApiResponse | StringUtils | - | Input validation, response formatting |
| **account-service** | AccountEventMessage | - | - | JMS message production |
| **auth-service** | UserEventMessage | - | - | JMS event publishing |

---

## 🎯 Key Benefits Demonstrated

### 1. **Consistency**
All services use the same `ApiResponse<T>` format:
```json
{
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "timestamp": "2026-06-23T10:30:00",
  "path": null
}
```

### 2. **Code Reuse**
Instead of implementing email validation 6 times:
```java
// Before: Each service implements its own
if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}$"))

// After: Use common-lib once
if (!StringUtils.isValidEmail(email))
```

### 3. **Maintainability**
Update once in `common-lib`, applies everywhere:
```java
// Change date format in DateUtils.toDateTimeString()
// All 6 services automatically use new format
```

### 4. **Type Safety**
Shared DTOs ensure message structure consistency:
```java
// JMS messages use the same DTO across producer and consumers
AccountEventMessage msg = // guaranteed structure
```

---

## 🧪 Testing Common-lib Integration

### Build common-lib first:
```bash
cd common-lib
mvn clean install
```

### Test in audit-service:
```bash
# Create audit log - tests DateUtils, StringUtils, ApiResponse
curl -X POST http://localhost:8084/api/audit \
  -H "Content-Type: application/json" \
  -d '{
    "action": "TEST_ACTION",
    "username": "testuser",
    "details": "Testing common-lib integration"
  }'

# Expected response uses ApiResponse wrapper
{
  "success": true,
  "message": "Audit log created successfully",
  "data": { ... },
  "timestamp": "2026-06-23T10:30:00"
}
```

### Test in email-service:
```bash
# Test email validation - StringUtils.isValidEmail()
curl -X POST http://localhost:8083/api/notifications/email \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "invalid-email",
    "subject": "Test",
    "body": "Testing"
  }'

# Should fail with: "Invalid email address format"
```

### Test in history-service:
```bash
# Test JSON validation - JsonUtils
curl -X POST http://localhost:8085/api/history \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "TEST_EVENT",
    "payload": "invalid json",
    "createdAt": "2026-06-23T10:30:00"
  }'

# Should fail with: "Payload must be valid JSON format"
```

---

## 📝 Summary

**Common-lib utilities are now actively used in:**
- ✅ **4 services** for DTOs (ApiResponse, PageResponse, AccountEventMessage, UserEventMessage)
- ✅ **4 services** for StringUtils (validation, truncation, email checking)
- ✅ **3 services** for DateUtils (timestamp handling, formatting)
- ✅ **1 service** for JsonUtils (JSON validation)
- ✅ **1 service** for ResourceNotFoundException (error handling)

This demonstrates the **JAR as Dependency pattern** where a shared library eliminates code duplication and ensures consistency across all microservices.
