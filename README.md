# RapidX Microservices Suite

A robust, enterprise-grade Java/Spring Boot microservices architecture designed to manage user registration, authentication, counterparty accounts, history logging, and real-time audit logging with multi-database integration (PostgreSQL, MongoDB, IBM DB2) and ActiveMQ messaging.

---

## 🏗️ Architecture & Component Overview

The suite consists of **six Java Spring Boot microservices** and **four infrastructure datastores/message brokers**:

### Services

| Service Name | Port | Primary Database / Dependency | Purpose |
| :--- | :--- | :--- | :--- |
| **`auth-service`** | `8081` | PostgreSQL (`auth_db`) | Registers users, validates credentials, issues JWT tokens, and exposes user query filters. |
| **`account-service`** | `8080` | PostgreSQL (`acct_db`) | Manages Counterparty Account records. Connects to `email-service` for notifications and runs ActiveMQ messaging. |
| **`aggregator-service`** | `8082` | H2 (in-memory, local) | Acts as an orchestration gateway. Combines authentication validation and account operations into client-facing portal endpoints. |
| **`email-service`** | `8083` | None | Simulates email notification sending by logging events sent from other microservices. |
| **`audit-service`** | `8084` | MongoDB (`audit_db`) | Captures and persists logs for audit compliance. |
| **`history-service`** | `8085` | IBM DB2 (`histdb`) | Tracks historical records for system state transitions. |

### Infrastructure

*   **PostgreSQL** (Port `5433` on host, `5432` in Docker): Houses databases for authentication (`auth_db`) and accounts (`acct_db`).
*   **MongoDB** (Port `27017`): NoSQL store for auditing (`audit_db`).
*   **IBM DB2** (Port `50000`): Enterprise database for tracking history (`histdb`).
*   **Apache ActiveMQ** (Port `61616` TCP, `8161` Web Console): Handles asynchronous messaging between services.

---

## 🔌 API Endpoints Summary

Below are the primary HTTP REST routes exposed by the microservices:

### 1. Gateway Portal (`aggregator-service`)
*   `POST /api/portal/register` — Register a new user (delegates to auth-service).
*   `POST /api/portal/login` — Log in a user and retrieve a JWT token (delegates to auth-service).
*   `GET /api/portal/accounts/filter` — Filter user/counterparty accounts using dynamic JPA Specifications (requires JWT).
*   `GET /api/portal/accounts/update-family/{id}` — Sync account updates downstream to `account-service` (requires JWT).
*   `GET /api/portal/accounts/quick-search` — Performs a quick search on organizations/counterparty accounts (requires JWT).

### 2. Authentication (`auth-service`)
*   `POST /api/auth/register` — Creates a new user account.
*   `POST /api/auth/login` — Authenticates credentials and returns a JWT token.
*   `GET /api/auth/validate` — Validates the authorization header's JWT and returns user details.
*   `GET /api/auth/users/filter` — Admin query route using dynamic filters.

### 3. Accounts (`account-service`)
*   `GET /accounts` — List accounts (supports filtering by `orgId`, `roleStatus`, `lineOfBusiness`).
*   `POST /accounts/create` — Create a counterparty account (dispatches email alert via `email-service`).
*   `GET /accounts/filter` — Query accounts dynamically via JPA Specifications.
*   `GET /accounts/update-family/{id}` — Updates the account's counterparty name.
*   `GET /accounts/quick-search` — Queries the organizations search view.

### 4. Auditing (`audit-service`)
*   `POST /api/audit` — Append a new audit event log.
*   `GET /api/audit` — List all audit logs stored in MongoDB.

### 5. History (`history-service`)
*   `POST /api/history` — Create a state history record in DB2.
*   `GET /api/history` — Retrieve all history logs.

### 6. Email Sim (`email-service`)
*   `POST /api/notifications/email` — Accept and log mail dispatches.

---

## 📮 Request Body Payloads (for Postman)

When calling these endpoints, ensure you configure the request header: `Content-Type: application/json`.

### 1. User Registration
*   **Endpoints:** `POST http://localhost:8082/api/portal/register` (Gateway) or `POST http://localhost:8081/api/auth/register` (Direct)
*   **JSON Body:**
```json
{
  "username": "johndoe",
  "password": "securepassword123",
  "email": "johndoe@example.com",
  "roles": ["ROLE_USER", "ROLE_ADMIN"]
}
```

### 2. User Login / Authentication
*   **Endpoints:** `POST http://localhost:8082/api/portal/login` (Gateway) or `POST http://localhost:8081/api/auth/login` (Direct)
*   **JSON Body:**
```json
{
  "username": "johndoe",
  "password": "securepassword123"
}
```
*Note: The response will contain a JWT token. In subsequent requests to protected endpoints (e.g., Aggregator portal routes), pass this token in the header as: `Authorization: Bearer <your_jwt_token>`.*

### 3. Create Counterparty Account
*   **Endpoint:** `POST http://localhost:8080/accounts/create`
*   **JSON Body:**
```json
{
  "nameCntprtyAcct": "Acme Corp Ltd",
  "idOrgtn": 1001,
  "ucsCntPrtyAcctRoleSts": "ACTIVE",
  "ucsCntPrtyAcctRoleAssn": [
    {
      "uCSliofBusCd": {
        "id": 1,
        "liOfBus": "Commercial Banking"
      }
    }
  ]
}
```

### 4. Create Audit Log
*   **Endpoint:** `POST http://localhost:8084/api/audit`
*   **JSON Body:**
```json
{
  "action": "USER_LOGIN",
  "username": "johndoe",
  "details": "Successfully logged in from IP 192.168.1.50",
  "timestamp": "2026-06-17T15:30:00"
}
```
*Note: `timestamp` is optional. If not provided, the server defaults to the current system time.*

### 5. Create History Record
*   **Endpoint:** `POST http://localhost:8085/api/history`
*   **JSON Body:**
```json
{
  "eventType": "ACCOUNT_FAMILY_UPDATE",
  "payload": "{\"id\": 1, \"oldName\": \"Acme Corp\", \"newName\": \"Acme Corp Ltd\"}",
  "createdAt": "2026-06-17T15:30:00"
}
```
*Note: `createdAt` is optional. If not provided, the server defaults to the current system time.*

### 6. Send Email Notification (Simulated)
*   **Endpoint:** `POST http://localhost:8083/api/notifications/email`
*   **JSON Body:**
```json
{
  "recipient": "admin@rapidx.com",
  "subject": "System Warning",
  "body": "Connection load exceeded threshold limits."
}
```

---

## 🛠️ Prerequisites

Before getting started, make sure you have the following installed:
*   [Docker](https://www.docker.com/products/docker-desktop) and **Docker Compose**
*   [Java 17 JDK](https://adoptium.net/temurin/releases/?version=17) (only if running services locally outside Docker)
*   [Maven 3.x](https://maven.apache.org/download.cgi) (only if running services locally outside Docker)

---

## 🚀 How to Run the Application

### Option A: Running the Entire Suite via Docker Compose (Recommended)

This is the simplest option as it orchestrates all databases, brokers, and services in a virtual network.

1.  **Start all services and datastores:**
    ```bash
    docker compose up --build
    ```
    To run in detached (background) mode:
    ```bash
    docker compose up -d --build
    ```

2.  **Verify running containers:**
    ```bash
    docker compose ps
    ```

3.  **Shutdown all services:**
    ```bash
    docker compose down
    ```

---

### Option B: Running Microservices Locally (with Docker-managed Infrastructure)

If you are developing or debugging and want to run individual Spring Boot services locally on your machine, you can spin up the datastores via Docker first, then run each service via Maven.

1.  **Launch only the Databases and Infrastructure containers:**
    ```bash
    docker compose up -d postgres activemq mongodb db2
    ```

2.  **Verify databases are running and ports are bound:**
    *   PostgreSQL is exposed at port `5433` on the host.
    *   MongoDB is exposed at port `27017` on the host.
    *   IBM DB2 is exposed at port `50000` on the host.
    *   ActiveMQ console is accessible at `http://localhost:8161`.

3.  **Run Services:**
    Navigate into any service's subdirectory and launch it using Maven:
    ```bash
    cd <service-folder>
    mvn spring-boot:run
    ```

    > [!NOTE]  
    > Since PostgreSQL is exposed on host port `5433` (rather than container internal port `5432`), you may need to override the connection URLs via environment variables when starting services locally:
    > *   For `auth-service`: `DATABASE_URL=jdbc:postgresql://localhost:5433/auth_db mvn spring-boot:run`
    > *   For `account-service`: `DATABASE_URL=jdbc:postgresql://localhost:5433/acct_db mvn spring-boot:run`

---

## 📖 Swagger / OpenAPI Documentation

Each microservice includes Swagger UI for interactive API documentation and testing. Once services are running, access them at the following URLs:

*   **Auth Service API:** [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)
*   **Account Service API:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
*   **Aggregator Service API:** [http://localhost:8082/swagger-ui.html](http://localhost:8082/swagger-ui.html)

---

## 🔄 Microservices Communication Patterns

This project demonstrates **three primary patterns** for microservice communication, each serving different use cases:

### 1. 📚 Common Library Pattern (JAR as Dependency)

**Purpose:** Share common code, DTOs, utilities, exceptions, and security components across all microservices.

**Implementation:**
*   **Module:** `common-lib` (located in `/common-lib`)
*   **Included in:** All six microservices as a Maven dependency
*   **Contents:**
    *   **DTOs:** `ApiResponse`, `ErrorResponse`, `PageResponse`, `AccountEventMessage`, `UserEventMessage`
    *   **Utilities:** `DateUtils`, `StringUtils`, `JsonUtils`
    *   **Exceptions:** `BusinessException`, `ResourceNotFoundException`, `ValidationException`, `ServiceUnavailableException`, `CommonExceptionHandler`
    *   **Security:** `JwtUtil`, `SecurityConstants`, `RequestContext`

**Benefits:**
*   ✅ Eliminates code duplication across services
*   ✅ Ensures consistency in DTOs and error handling
*   ✅ Simplifies maintenance (update once, apply everywhere)
*   ✅ Provides shared security utilities for JWT handling

**Usage Example:**
```java
// Import common DTOs
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.util.DateUtils;

// Use in any microservice
ApiResponse<User> response = ApiResponse.success("User created", user);
String formattedDate = DateUtils.toIsoString(LocalDateTime.now());
```

---

### 2. 📬 JMS (Java Message Service) Messaging Patterns

The suite demonstrates **two JMS messaging patterns** using **ActiveMQ**:

#### Pattern 2A: Point-to-Point (Queue) Pattern

**Purpose:** Send messages to a queue where **only one consumer** receives each message. Ideal for load balancing and ensuring message processing by exactly one service.

**Implementation:**
*   **Producer:** `account-service` sends account events to `account.events.queue`
*   **Consumer:** `audit-service` consumes account events from the queue
*   **Queue Name:** `account.events.queue`

**How It Works:**
1.  When an account is created via `POST /accounts/create`, `account-service` creates an `AccountEventMessage` and sends it to the queue
2.  `audit-service` listens on the queue and consumes the message
3.  Only **one consumer** (audit-service instance) receives each message
4.  The message is persisted to MongoDB audit log

**Code References:**
*   Producer: `account-service/src/main/java/com/rapidx/account/messaging/AccountEventProducer.java`
*   Consumer: `audit-service/src/main/java/com/rapidx/audit/messaging/AccountEventConsumer.java`
*   Configuration: `account-service/src/main/java/com/rapidx/account/config/JmsConfig.java`

**Testing:**
```bash
# Create an account
curl -X POST http://localhost:8080/accounts/create \
  -H "Content-Type: application/json" \
  -d '{
    "nameCntprtyAcct": "Test Corp",
    "idOrgtn": 1001,
    "ucsCntPrtyAcctRoleSts": "ACTIVE"
  }'

# Check audit-service logs to see the message consumed
docker logs audit-service
```

---

#### Pattern 2B: Publish-Subscribe (Topic) Pattern

**Purpose:** Broadcast messages to a topic where **all subscribers** receive each message. Ideal for event broadcasting, notifications, and multi-service coordination.

**Implementation:**
*   **Publisher:** `auth-service` publishes user events to `user.events.topic`
*   **Subscribers:**
    *   `audit-service` - Logs events to MongoDB
    *   `email-service` - Sends email notifications
    *   `history-service` - Stores events in DB2 history
*   **Topic Name:** `user.events.topic`

**How It Works:**
1.  When a user registers or logs in via `auth-service`, a `UserEventMessage` is published to the topic
2.  **All three subscribers** receive the same message simultaneously:
    *   `audit-service` persists the event to audit log
    *   `email-service` sends welcome/notification emails
    *   `history-service` stores the event in DB2 for historical tracking
3.  Each subscriber processes the message independently

**Code References:**
*   Publisher: `auth-service/src/main/java/com/rapidx/auth/messaging/UserEventPublisher.java`
*   Subscribers:
    *   `audit-service/src/main/java/com/rapidx/audit/messaging/UserEventSubscriber.java`
    *   `email-service/src/main/java/com/rapidx/email/messaging/UserEventSubscriber.java`
    *   `history-service/src/main/java/com/rapidx/history/messaging/UserEventSubscriber.java`

**Testing:**
```bash
# Register a new user
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "password123",
    "email": "test@example.com",
    "roles": ["ROLE_USER"]
  }'

# Check all three service logs to see the topic message received
docker logs audit-service    # See audit log entry
docker logs email-service    # See email notification simulation
docker logs history-service  # See history record created
```

**JMS Configuration:**
*   **Broker URL:** `tcp://localhost:61616` (ActiveMQ)
*   **Web Console:** [http://localhost:8161/admin](http://localhost:8161/admin) (admin/admin)
*   **Queues:** `account.events.queue`
*   **Topics:** `user.events.topic`

---

### 3. 🌐 Asynchronous REST API Pattern

**Purpose:** Enable non-blocking, parallel HTTP calls between microservices for improved performance and responsiveness.

**Implementation:**
*   **Service:** `aggregator-service` acts as the orchestrator
*   **Technology:** Spring WebFlux `WebClient` and Java `CompletableFuture`
*   **Targets:** Calls `audit-service`, `history-service`, and other services asynchronously

**Patterns Demonstrated:**

#### Pattern 3A: Simple Async Call (Reactor Mono)
Single non-blocking REST call using reactive programming.

**Endpoint:** `GET /api/async/audit`

**Code:** `aggregator-service/src/main/java/com/rapidx/aggregator/service/AsyncServiceAggregator.java:fetchAuditLogsAsync()`

```bash
curl http://localhost:8082/api/async/audit
```

---

#### Pattern 3B: Parallel Async Calls (Mono.zip)
Multiple services called **in parallel**, responses aggregated.

**Endpoint:** `GET /api/async/aggregate`

**Code:** `asyncServiceAggregator.aggregateServicesDataAsync()`

**How It Works:**
1.  Simultaneously calls `audit-service` and `history-service`
2.  Waits for both to complete (runs in parallel, not sequential)
3.  Aggregates responses into a single JSON payload

```bash
curl http://localhost:8082/api/async/aggregate
```

---

#### Pattern 3C: CompletableFuture Pattern
Traditional Java async approach for comparison.

**Endpoint:** `GET /api/async/aggregate-future`

**Code:** `asyncServiceAggregator.aggregateWithCompletableFuture()`

```bash
curl http://localhost:8082/api/async/aggregate-future
```

---

#### Pattern 3D: Resilient Async with Fallback
Graceful degradation - continues even if some services fail.

**Endpoint:** `GET /api/async/aggregate-resilient`

**Code:** `asyncServiceAggregator.aggregateWithFallback()`

**How It Works:**
*   If `audit-service` is down, returns fallback data
*   If `history-service` is down, returns fallback data
*   Never fails completely - always returns a response

```bash
curl http://localhost:8082/api/async/aggregate-resilient
```

**Code References:**
*   Controller: `aggregator-service/src/main/java/com/rapidx/aggregator/controller/AsyncAggregatorController.java`
*   Service: `aggregator-service/src/main/java/com/rapidx/aggregator/service/AsyncServiceAggregator.java`
*   Configuration: `aggregator-service/src/main/java/com/rapidx/aggregator/config/WebClientConfig.java`

**WebClient Configuration:**
*   Uses individual `WebClient` beans for each target service
*   Configurable base URLs, timeouts, and headers
*   Supports reactive and non-reactive (blocking) modes

---

## 📊 Pattern Comparison Matrix

| Pattern | Use Case | Pros | Cons | When to Use |
|---------|----------|------|------|-------------|
| **Common Library (JAR)** | Shared code, DTOs, utilities | ✅ No duplication<br>✅ Easy maintenance<br>✅ Type safety | ⚠️ Tight coupling<br>⚠️ Version management | Stable, shared domain models and utilities |
| **JMS Queue (P2P)** | Task distribution, load balancing | ✅ Exactly-once delivery<br>✅ Load balancing<br>✅ Decoupling | ⚠️ Requires broker<br>⚠️ Message ordering challenges | Background jobs, work distribution |
| **JMS Topic (Pub-Sub)** | Event broadcasting, notifications | ✅ Multiple consumers<br>✅ Event-driven<br>✅ Loose coupling | ⚠️ All subscribers must be active<br>⚠️ Message duplication | System-wide events, audit logs, notifications |
| **Async REST** | Aggregation, orchestration | ✅ Fast parallel calls<br>✅ HTTP standard<br>✅ Resilience support | ⚠️ Network overhead<br>⚠️ Error handling complexity | API aggregation, client-facing gateways |

---

## 🧪 Testing the Patterns

### Test JMS Queue Pattern
1.  Start all services: `docker compose up -d`
2.  Create an account: `POST http://localhost:8080/accounts/create`
3.  Check audit logs: `docker logs audit-service | grep "JMS QUEUE PATTERN"`

### Test JMS Topic Pattern
1.  Register a user: `POST http://localhost:8081/api/auth/register`
2.  Check all subscribers:
    ```bash
    docker logs audit-service | grep "JMS TOPIC PATTERN (AUDIT)"
    docker logs email-service | grep "JMS TOPIC PATTERN (EMAIL)"
    docker logs history-service | grep "JMS TOPIC PATTERN (HISTORY)"
    ```

### Test Async REST Pattern
1.  Call async aggregator: `GET http://localhost:8082/api/async/aggregate`
2.  Observe parallel execution in logs: `docker logs aggregator-service`
3.  Test resilience: Stop one service and call `/api/async/aggregate-resilient`

---

## 📦 Common Library Usage

To use the common library in a new microservice:

1.  **Add dependency to `pom.xml`:**
    ```xml
    <dependency>
        <groupId>com.rapidx</groupId>
        <artifactId>common-lib</artifactId>
        <version>0.0.1-SNAPSHOT</version>
    </dependency>
    ```

2.  **Build common-lib first:**
    ```bash
    cd common-lib
    mvn clean install
    ```

3.  **Import and use:**
    ```java
    import com.rapidx.common.dto.ApiResponse;
    import com.rapidx.common.exception.ResourceNotFoundException;
    import com.rapidx.common.util.DateUtils;
    ```
