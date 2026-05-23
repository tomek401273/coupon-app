# Technology Stack

## Overview
This document describes the technology choices and rationale for **coupon-app**, a Spring Boot backend service built as an Empik recruitment exercise.

## Languages

### Java (21 LTS, planned)
- **Usage**: 100% of codebase.
- **Rationale**: Required JVM language for the exercise; Java is the most common backend language in the target organization, so an idiomatic Java implementation is the clearest signal for reviewers.
- **Key Features Used**: records (for DTOs), `var` for local inference, pattern matching, sealed types where useful, modern Optional/Stream usage.

## Frameworks

### Frontend
Not applicable — this is a headless REST service.

### Backend
- **Spring Boot 3.x** — auto-configuration, embedded server, opinionated defaults; the de facto standard for JVM backend services and the expected stack for the exercise.
- **Spring Web (MVC)** — REST controllers and HTTP plumbing.
- **Spring Data JPA** — repository abstraction over PostgreSQL.
- **Spring Validation (Jakarta Bean Validation)** — declarative request validation.

### Testing
- **JUnit 5 (Jupiter)** — test runner.
- **AssertJ** — fluent assertions.
- **Mockito** — mocking for unit tests.
- **Spring Boot Test** — `@SpringBootTest` / `@WebMvcTest` / `@DataJpaTest` slices for integration tests.
- **Testcontainers (PostgreSQL)** — real PostgreSQL in integration tests instead of H2 to avoid dialect drift.

## Database

### PostgreSQL (16, planned)
- **Type**: Relational (RDBMS).
- **ORM/Client**: Spring Data JPA / Hibernate; JDBC driver `org.postgresql:postgresql`.
- **Rationale**: Production-grade open-source RDBMS, ubiquitous in Spring Boot stacks, supports the concurrency primitives needed for atomic coupon redemption (row locking, transactional updates).

## Build Tools & Package Management
- **Maven** (default; can swap to Gradle) — declarative build, plays well with Spring Boot's BOM, familiar to reviewers.
- **Spring Boot Maven Plugin** — `spring-boot:run`, repackaged executable JAR.

## Infrastructure

### Containerization
- **Docker** (planned, Phase 2) — `Dockerfile` for the app, `docker-compose.yml` with a PostgreSQL service for one-command local bring-up.

### CI/CD
Not in scope for the exercise; can be added (GitHub Actions) if desired.

### Hosting
Not deployed — runs locally for review.

## Development Tools

### Linting & Formatting
- **Spotless** (planned) with `google-java-format` for consistent code style.

### Type Checking
Native to Java — handled by `javac`.

### Migrations
- **Liquibase** — versioned YAML changesets under `src/main/resources/db/changelog/`, with a raw-SQL
  changeset for the functional unique index on `lower(code)`.

## Key Dependencies
- `org.springframework.boot:spring-boot-starter-web`
- `org.springframework.boot:spring-boot-starter-data-jpa`
- `org.springframework.boot:spring-boot-starter-validation`
- `org.postgresql:postgresql`
- `org.liquibase:liquibase-core`
- `org.springdoc:springdoc-openapi-starter-webmvc-ui`
- `org.springframework.boot:spring-boot-starter-test` (test scope)
- `org.springframework.boot:spring-boot-testcontainers` + `org.testcontainers:postgresql` (test scope)

## Version Management
- Spring Boot BOM (`spring-boot-dependencies`) drives transitive versions.
- Java version pinned in `pom.xml` (`<java.version>21</java.version>`).
- PostgreSQL image tag pinned in Testcontainers and `docker-compose.yml`.

## Migration Path
Not applicable — greenfield project.

---
*Last Updated*: 2026-05-23
*Auto-detected*: nothing yet (empty repository at init time); all entries are planned choices captured from the user during `/maister:init`.
