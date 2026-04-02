# Spring Boot Soft Delete — Logical Deletion Pattern

A production-ready demonstration of the **Soft Delete (Logical Deletion) Pattern** using Spring Boot 3.4, Hibernate 6, and Spring Data JPA. This project showcases industry-standard practices for safely managing data lifecycle without permanent data loss.

---

## Table of Contents

1. [What is Soft Delete?](#what-is-soft-delete)
2. [How It Works — Core Mechanism](#how-it-works--core-mechanism)
3. [Technology Stack](#technology-stack)
4. [Project Structure](#project-structure)
5. [Getting Started](#getting-started)
6. [API Endpoints](#api-endpoints)
7. [API Workflow — Step-by-Step](#api-workflow--step-by-step)
8. [Swagger UI](#swagger-ui)
9. [H2 Database Console](#h2-database-console)
10. [Unit Tests](#unit-tests)
11. [Advantages & Industry Best Practices Applied](#advantages--industry-best-practices-applied)
12. [Scaling to Production](#scaling-to-production)

---

## What is Soft Delete?

**Soft Delete** (also called **Logical Deletion**) is a data management pattern where records are never physically removed from the database. Instead, a marker (typically a `deleted_at` timestamp) is set on the record to flag it as deleted.

| Approach | Database Row | Recoverable | Audit Trail |
|---|---|---|---|
| **Hard Delete** | Removed permanently | No | No |
| **Soft Delete** | Remains in DB | Yes | Yes |

The record stays in the database but is **invisible** to all normal queries — as if it was deleted — until explicitly restored or permanently removed.

---

## How It Works — Core Mechanism

This project uses three key Hibernate annotations to implement the pattern transparently:

### 1. `@SQLDelete` — Intercept the DELETE

```java
@SQLDelete(sql = "UPDATE users SET deleted_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP WHERE id = ?")
```

When `repository.delete(user)` is called, Hibernate **does not execute** `DELETE FROM users`. Instead, it runs the custom SQL above — setting `deleted_at` to the current timestamp. The row remains in the database.

### 2. `@SQLRestriction` — Automatic Filtering

```java
@SQLRestriction("deleted_at IS NULL")
```

Hibernate appends `AND deleted_at IS NULL` to **every** generated SQL query (findAll, findById, JPQL, derived queries). Soft-deleted records become completely invisible to normal operations — no code changes required across your application.

### 3. Native Queries — Bypass the Filter Intentionally

For admin/audit operations (view deleted records, restore, hard delete), native SQL queries bypass `@SQLRestriction`:

```java
@Query(value = "SELECT * FROM users WHERE deleted_at IS NOT NULL", nativeQuery = true)
List<User> findAllDeleted();
```

### Database State Visualization

```
ID | Name         | Email                    | deleted_at          | (visible to findAll?)
---|--------------|--------------------------|---------------------|----------------------
1  | Alice Johnson| alice@example.com        | NULL                | YES (active)
2  | Bob Smith    | bob@example.com          | 2024-01-15 10:30:00 | NO  (soft-deleted)
3  | Carol W.     | carol@example.com        | NULL                | YES (active)
```

---

## Technology Stack

| Technology | Version | Purpose |
|---|---|---|
| **Spring Boot** | 3.4.0 | Application framework |
| **Java** | 17 | Programming language |
| **Spring Data JPA** | (via Boot) | Repository abstraction |
| **Hibernate** | 6.6.x | ORM / `@SQLDelete`, `@SQLRestriction` |
| **H2 Database** | (via Boot) | In-memory database for demo |
| **Lombok** | (via Boot) | Boilerplate reduction |
| **SpringDoc OpenAPI** | 2.7.0 | Swagger UI / API documentation |
| **Mockito** | (via Boot) | Unit testing / mocking |
| **AssertJ** | (via Boot) | Fluent test assertions |
| **Maven** | 3.x | Build tool |

---

## Project Structure

```
springboot-soft-delete/
├── src/
│   ├── main/
│   │   ├── java/com/example/softdelete/
│   │   │   ├── SoftDeleteApplication.java        # Entry point + @EnableJpaAuditing
│   │   │   ├── config/
│   │   │   │   ├── DataLoader.java               # Seeds sample users on startup
│   │   │   │   └── SwaggerConfig.java            # OpenAPI / Swagger configuration
│   │   │   ├── controller/
│   │   │   │   └── UserController.java           # REST endpoints
│   │   │   ├── dto/
│   │   │   │   ├── UserRequest.java              # Create/Update request body
│   │   │   │   └── UserResponse.java             # API response body
│   │   │   ├── entity/
│   │   │   │   ├── BaseEntity.java               # Audit fields (createdAt, updatedAt, deletedAt)
│   │   │   │   └── User.java                     # @SQLDelete + @SQLRestriction entity
│   │   │   ├── exception/
│   │   │   │   ├── ErrorResponse.java            # Standard error response body
│   │   │   │   ├── GlobalExceptionHandler.java   # @RestControllerAdvice
│   │   │   │   └── ResourceNotFoundException.java
│   │   │   ├── repository/
│   │   │   │   └── UserRepository.java           # JPA repo + native queries
│   │   │   └── service/
│   │   │       ├── UserService.java              # Interface
│   │   │       └── UserServiceImpl.java          # Business logic
│   │   └── resources/
│   │       └── application.yml                   # App + H2 + Swagger configuration
│   └── test/
│       └── java/com/example/softdelete/
│           └── service/
│               └── UserServiceImplTest.java       # 16 Mockito unit tests
├── .gitignore
├── pom.xml
└── README.md
```

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.6+

### Run the Application

```bash
# Clone / navigate to the project
cd springboot-soft-delete

# Build and run
mvn spring-boot:run
```

The application starts on **http://localhost:8080**.

On startup, `DataLoader` automatically seeds 5 sample users into the H2 in-memory database.

### Run Unit Tests

```bash
mvn test
```

All 16 unit tests should pass.

### Build JAR

```bash
mvn clean package
java -jar target/springboot-soft-delete-1.0.0.jar
```

---

## API Endpoints

| Method | Endpoint | Description | HTTP Status |
|--------|----------|-------------|-------------|
| `POST` | `/api/users` | Create a new user | `201 Created` |
| `GET` | `/api/users` | Get all **active** users | `200 OK` |
| `GET` | `/api/users/{id}` | Get active user by ID | `200 OK` / `404` |
| `PUT` | `/api/users/{id}` | Update an active user | `200 OK` / `404` |
| `DELETE` | `/api/users/{id}` | **Soft delete** a user | `204 No Content` |
| `PATCH` | `/api/users/{id}/restore` | **Restore** a soft-deleted user | `200 OK` / `404` |
| `GET` | `/api/users/deleted` | Get all soft-deleted users | `200 OK` |
| `DELETE` | `/api/users/{id}/hard` | **Hard delete** (permanent) | `204 No Content` |

---

## API Workflow — Step-by-Step

The following workflow demonstrates the complete lifecycle of a user record. You can execute these using Swagger UI or `curl`.

### Step 1 — View Pre-loaded Active Users

```bash
GET http://localhost:8080/api/users
```

Returns 5 active users loaded by `DataLoader`. Response includes `"deleted": false` and `"deletedAt": null` for all.

### Step 2 — Create a New User

```bash
POST http://localhost:8080/api/users
Content-Type: application/json

{
  "name": "Frank Castle",
  "email": "frank.castle@example.com",
  "department": "Security",
  "role": "Security Engineer"
}
```

Returns `201 Created` with the new user object including `id`, `createdAt`, `updatedAt`, and `deletedAt: null`.

### Step 3 — Get User by ID

```bash
GET http://localhost:8080/api/users/1
```

Returns the active user. If the user has been soft-deleted, this returns `404 Not Found` — the record is invisible to normal queries.

### Step 4 — Update the User

```bash
PUT http://localhost:8080/api/users/1
Content-Type: application/json

{
  "name": "Alice Johnson",
  "email": "alice.johnson@example.com",
  "department": "Engineering",
  "role": "Principal Engineer"
}
```

Returns `200 OK` with updated fields. `updatedAt` is automatically refreshed by JPA Auditing.

### Step 5 — Soft Delete the User

```bash
DELETE http://localhost:8080/api/users/1
```

Returns `204 No Content`. Behind the scenes, Hibernate executes:

```sql
UPDATE users SET deleted_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP WHERE id = 1
```

The row **still exists** in the database, but is now invisible to all standard queries.

### Step 6 — Verify the User is Hidden

```bash
GET http://localhost:8080/api/users/1
```

Returns **`404 Not Found`** — `@SQLRestriction("deleted_at IS NULL")` filters the record out.

```bash
GET http://localhost:8080/api/users
```

The deleted user no longer appears in the active users list.

### Step 7 — View All Soft-Deleted Users (Admin View)

```bash
GET http://localhost:8080/api/users/deleted
```

Returns all users where `deleted_at IS NOT NULL`. This uses a native query that bypasses `@SQLRestriction`. Each record has `"deleted": true` and a non-null `"deletedAt"` timestamp.

### Step 8 — Restore the User

```bash
PATCH http://localhost:8080/api/users/1/restore
```

Returns `200 OK` with the restored user. Behind the scenes:

```sql
UPDATE users SET deleted_at = NULL, updated_at = CURRENT_TIMESTAMP WHERE id = 1
```

The user is now active again and visible in all standard queries.

### Step 9 — Hard Delete (Permanent)

```bash
DELETE http://localhost:8080/api/users/1/hard
```

Returns `204 No Content`. The row is **permanently removed** from the database. This works on both active and soft-deleted users. This action cannot be undone.

### Verify Permanent Deletion

```bash
GET http://localhost:8080/api/users/deleted
GET http://localhost:8080/api/users/1
```

Both return `404` — the record is completely gone.

---

## Swagger UI

Swagger UI provides a full interactive interface to test all API endpoints.

**URL:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

**OpenAPI JSON spec:** [http://localhost:8080/api-docs](http://localhost:8080/api-docs)

All endpoints are documented with:
- Request/response schemas
- Field-level descriptions and examples
- HTTP status code explanations
- Try-it-out enabled by default

---

## H2 Database Console

The H2 web console lets you directly inspect the database and observe the soft delete mechanism at the SQL level.

**URL:** [http://localhost:8080/h2-console](http://localhost:8080/h2-console)

**Connection settings:**

| Field | Value |
|---|---|
| JDBC URL | `jdbc:h2:mem:softdeletedb` |
| Username | `sa` |
| Password | _(leave blank)_ |

### Useful Queries

```sql
-- All rows including soft-deleted (bypasses @SQLRestriction)
SELECT * FROM users;

-- Only active users (what @SQLRestriction applies)
SELECT * FROM users WHERE deleted_at IS NULL;

-- Only soft-deleted users
SELECT * FROM users WHERE deleted_at IS NOT NULL;

-- Count active vs deleted
SELECT
  SUM(CASE WHEN deleted_at IS NULL THEN 1 ELSE 0 END) AS active,
  SUM(CASE WHEN deleted_at IS NOT NULL THEN 1 ELSE 0 END) AS deleted
FROM users;
```

---

## Unit Tests

Located at: `src/test/java/com/example/softdelete/service/UserServiceImplTest.java`

### Test Coverage — 16 Tests

| Test Group | Test Case |
|---|---|
| `createUser()` | Creates and returns a new user with active status |
| `getAllUsers()` | Returns list of active users |
| `getAllUsers()` | Returns empty list when no active users |
| `getUserById()` | Returns user when found and active |
| `getUserById()` | Throws `ResourceNotFoundException` when not found / soft-deleted |
| `updateUser()` | Updates and returns modified user |
| `updateUser()` | Throws `ResourceNotFoundException`, skips save |
| `softDeleteUser()` | Calls `repository.delete()` which triggers `@SQLDelete` |
| `softDeleteUser()` | Throws exception when user not found |
| `restoreUser()` | Restores deleted user, response has `deletedAt=null`, `deleted=false` |
| `restoreUser()` | Throws exception when no deleted user found |
| `getAllDeletedUsers()` | Returns deleted users with `deleted=true` and non-null `deletedAt` |
| `getAllDeletedUsers()` | Returns empty list when none deleted |
| `hardDeleteUser()` | Permanently deletes an active user |
| `hardDeleteUser()` | Permanently deletes a soft-deleted user |
| `hardDeleteUser()` | Throws exception when user not found at all |

Tests use:
- `@ExtendWith(MockitoExtension.class)` — Mockito for mocking
- `@Mock` / `@InjectMocks` — Dependency injection via mocking
- **AssertJ** — Fluent assertions (`assertThat`, `assertThatThrownBy`, `assertThatCode`)
- `@Nested` + `@DisplayName` — Organized, readable test structure

Run tests:
```bash
mvn test
```

---

## Advantages & Industry Best Practices Applied

### 1. Data Preservation and Auditability

Physical deletion is permanent and unrecoverable. Soft delete preserves the full history of every record. Regulatory frameworks like **GDPR**, **HIPAA**, **SOX**, and **PCI-DSS** often require audit trails for data changes. With soft delete, you have a complete lifecycle record including when data was created, modified, and removed — and by whom (with additional `deleted_by` fields).

### 2. Referential Integrity Maintained

When a record is hard-deleted, foreign key references in related tables can break, cascade unexpectedly, or silently become orphaned. Soft delete keeps the row in place, so all existing foreign key references remain valid. No cascading side effects. No need to rewrite referential logic.

### 3. Accidental Deletion Recovery

Human error is inevitable. A mistakenly deleted record can be instantly restored via the `/restore` endpoint with zero data loss. This is impossible with physical deletion.

### 4. Transparent Filtering with `@SQLRestriction`

Using `@SQLRestriction("deleted_at IS NULL")` at the entity level means every Hibernate-generated query automatically excludes soft-deleted records. **No developer needs to remember to add `WHERE deleted_at IS NULL` manually** in every query. This prevents data leakage bugs and reduces cognitive load.

### 5. `@SQLDelete` Intercept — Transparent to Application Code

The `@SQLDelete` annotation overrides the DELETE SQL at the ORM level. Application code calls `repository.delete(entity)` as normal — the soft delete behavior is completely transparent. Existing code requires no modification to benefit from soft delete.

### 6. Timestamp-Based Deletion Marker (Best Practice)

Using `deleted_at TIMESTAMP` (rather than a `deleted BOOLEAN` flag) provides richer information:
- **When** was it deleted?
- Enables time-based cleanup jobs (`DELETE WHERE deleted_at < NOW() - INTERVAL 90 DAYS`)
- Supports auditing requirements that need deletion timestamps
- Allows sorting/filtering by deletion date

### 7. Separation of Concerns: Service Layer Transactions

All business logic is in the `@Service` layer with proper `@Transactional` annotations:
- Write operations: `@Transactional`
- Read operations: `@Transactional(readOnly = true)` — optimizes Hibernate session and DB connection pool

### 8. Native Query Bypass for Admin Operations

Admin/audit queries intentionally bypass `@SQLRestriction` using `nativeQuery = true`. This is the correct pattern — the filter should be invisible to standard application flows but accessible to privileged admin operations.

### 9. DTO Pattern (Request/Response Separation)

Entities are never exposed directly via the API. `UserRequest` (input) and `UserResponse` (output) DTOs decouple the API contract from the persistence model, allowing each to evolve independently without breaking the other.

### 10. Validation at the API Boundary

`@NotBlank`, `@Email`, and Bean Validation annotations on `UserRequest` enforce data integrity at the controller layer before any service or persistence logic runs. `GlobalExceptionHandler` translates validation failures into clean, structured error responses.

---

## Scaling to Production

### Replace H2 with a Production Database

Swap the H2 datasource for PostgreSQL, MySQL, or MariaDB:

```yaml
# application-prod.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/myapp
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate  # Never use create-drop in production
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
```

Add the PostgreSQL driver to `pom.xml`:

```xml
<dependency>
  <groupId>org.postgresql</groupId>
  <artifactId>postgresql</artifactId>
  <scope>runtime</scope>
</dependency>
```

### Database Migrations with Flyway or Liquibase

Never rely on `ddl-auto: create-drop` in production. Use a versioned migration tool:

```xml
<dependency>
  <groupId>org.flywaydb</groupId>
  <artifactId>flyway-core</artifactId>
</dependency>
```

Migration script (`V1__create_users_table.sql`):

```sql
CREATE TABLE users (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    email      VARCHAR(255) NOT NULL UNIQUE,
    department VARCHAR(255),
    role       VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    deleted_at TIMESTAMP
);

-- Critical index: all standard queries filter on deleted_at IS NULL
CREATE INDEX idx_users_deleted_at ON users (deleted_at);
```

### Index the `deleted_at` Column

The most critical performance optimization for soft delete at scale. Since every query filters on `deleted_at IS NULL`, a partial index makes lookups fast even with millions of rows:

```sql
-- PostgreSQL: partial index — only indexes active rows
CREATE INDEX idx_users_active ON users (id) WHERE deleted_at IS NULL;

-- Standard index for general use
CREATE INDEX idx_users_deleted_at ON users (deleted_at);
```

### Scheduled Purge Job — Data Retention Policy

Soft-deleted records accumulate over time. Implement a scheduled job to permanently purge records older than your retention policy (e.g., 90 days):

```java
@Component
@RequiredArgsConstructor
public class DataRetentionJob {

    private final UserRepository userRepository;

    @Scheduled(cron = "0 0 2 * * ?") // 2 AM daily
    @Transactional
    public void purgeExpiredDeletedRecords() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(90);
        userRepository.hardDeleteBeforeCutoff(cutoff);
        log.info("Purged soft-deleted records older than 90 days");
    }
}
```

Add the repository method:

```java
@Modifying
@Query(value = "DELETE FROM users WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff", nativeQuery = true)
void hardDeleteBeforeCutoff(@Param("cutoff") LocalDateTime cutoff);
```

### Add `deleted_by` for Full Audit Trails

For GDPR/compliance, track who performed the deletion:

```java
// In BaseEntity
@Column(name = "deleted_by")
private String deletedBy;
```

Capture from Spring Security context before calling delete:

```java
public void softDeleteUser(Long id) {
    User user = userRepository.findById(id).orElseThrow(...);
    user.setDeletedBy(SecurityContextHolder.getContext().getAuthentication().getName());
    userRepository.delete(user); // @SQLDelete sets deleted_at
}
```

### Spring Security — Role-Based Access to Admin Endpoints

Protect hard delete and admin audit endpoints:

```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.DELETE, "/api/users/*/hard").hasRole("ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/users/deleted").hasRole("ADMIN")
            .anyRequest().authenticated()
        );
        return http.build();
    }
}
```

### Caching Active Records

For read-heavy workloads, cache active user lookups to reduce database load:

```java
@Cacheable(value = "users", key = "#id", unless = "#result == null")
public UserResponse getUserById(Long id) { ... }

@CacheEvict(value = "users", key = "#id")
public void softDeleteUser(Long id) { ... }
```

### Integration Tests with TestContainers

For production-parity integration tests, use the same database engine:

```xml
<dependency>
  <groupId>org.testcontainers</groupId>
  <artifactId>postgresql</artifactId>
  <scope>test</scope>
</dependency>
```

```java
@SpringBootTest
@Testcontainers
class UserRepositoryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
```

### Multi-Tenancy Consideration

In multi-tenant systems, combine soft delete with tenant isolation:

```sql
CREATE INDEX idx_users_tenant_active ON users (tenant_id, deleted_at)
WHERE deleted_at IS NULL;
```

Use `@SQLRestriction` with tenant context:

```java
@SQLRestriction("deleted_at IS NULL AND tenant_id = :#{#tenantId}")
```

---

## Quick Reference

```
http://localhost:8080/swagger-ui.html   ← Interactive API testing
http://localhost:8080/h2-console        ← Database inspection
http://localhost:8080/api-docs          ← OpenAPI JSON spec
http://localhost:8080/api/users         ← Active users list
http://localhost:8080/api/users/deleted ← Soft-deleted users list
```
