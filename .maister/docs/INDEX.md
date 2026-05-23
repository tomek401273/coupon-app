# Documentation Index

**IMPORTANT**: Read this file at the beginning of any development task to understand available documentation and standards.

## Quick Reference

### Project Documentation
Project-level documentation covering vision, goals, roadmap, technology choices, and architecture for **coupon-app** — a Spring Boot backend coupon service built as an Empik recruitment exercise.

### Technical Standards
Coding standards, conventions, and best practices organized by domain (global, backend, testing). Frontend standards are not initialized — this is a backend-only service.

---

## Project Documentation

Located in `.maister/docs/project/`

#### Vision (`project/vision.md`)
Pitch, problem statement, target users (Empik recruitment reviewers), key features (create coupons; register coupon usage with case-insensitive codes, usage cap, IP-based country restriction, and per-user single-use), success criteria, and differentiators for **coupon-app**. Establishes that the goal is clean, production-quality Spring Boot code.

#### Roadmap (`project/roadmap.md`)
Phased delivery plan: Phase 1 MVP (project skeleton, `Coupon` + `CouponRedemption` domain model, JPA persistence + Liquibase, REST endpoints for create / redeem, IP-based country check, per-user single-use, global error handling, unit + integration tests incl. concurrency, README), Phase 2 polish (list/filter, OpenAPI, Docker compose), and out-of-scope future enhancements. Items tagged with effort (S/M/L).

#### Tech Stack (`project/tech-stack.md`)
Java 21 LTS, Spring Boot 3.x (Web MVC, Data JPA, Validation), PostgreSQL 16, JUnit 5 + AssertJ + Mockito + Spring Boot Test + Testcontainers (real PostgreSQL in integration tests), Maven build, Liquibase migrations, springdoc-openapi, Spotless + google-java-format. No frontend, no auth provider, no message broker.

#### Architecture (`project/architecture.md`)
Layered monolith pattern: Controller (`com.example.coupon.api`) → Service (`com.example.coupon.service`) → Repository (`com.example.coupon.repository`) → PostgreSQL, with JPA entities in `com.example.coupon.domain`, IP geolocation behind `com.example.coupon.geo`, and Liquibase changelogs in `db/changelog`. Documents data flow, error mapping via `@RestControllerAdvice` (RFC 7807), the `coupons` / `coupon_redemptions` schema (functional unique index on `lower(code)`, `UNIQUE (coupon_id, user_id)`), the atomic conditional-UPDATE concurrency strategy, and local-only deployment via `./mvnw spring-boot:run` or `docker-compose`.

---

## Technical Standards

### Global Standards

Located in `.maister/docs/standards/global/`

#### Error Handling (`standards/global/error-handling.md`)
Clear user messages without exposing internals, fail-fast validation, typed exceptions, centralized handling at boundaries, graceful degradation, retry with exponential backoff for transient failures, and guaranteed resource cleanup.

#### Validation (`standards/global/validation.md`)
Server-side validation always (client-side only for UX feedback), validate early and reject invalid data, field-specific error messages, allowlists over blocklists, type/format/range checks, input sanitization against injection, business-rule validation at the right layer, and consistent enforcement across all entry points.

#### Conventions (`standards/global/conventions.md`)
Predictable file/directory structure, up-to-date README, clean version control (clear commits, feature branches, meaningful PR descriptions), environment variables for config (never commit secrets), minimal dependencies, consistent code reviews, defined test coverage requirements, feature flags over long-lived branches, maintained changelog, and avoiding speculative code.

#### Coding Style (`standards/global/coding-style.md`)
Consistent naming patterns, automatic formatting tools, descriptive names over abbreviations, focused single-purpose functions, uniform indentation, no dead code, no backward-compatibility code unless required, and DRY (extract repeated logic).

#### Commenting (`standards/global/commenting.md`)
Let code speak for itself via structure and naming, comment sparingly only when logic isn't self-evident, and no change/changelog comments — comments are timeless explanations.

#### Minimal Implementation (`standards/global/minimal-implementation.md`)
Build only what's needed (no future stubs, no speculative abstractions, no unused factories/strategies/adapters), every method must be called or improve readability, delete exploration artifacts, review before commit, and treat unused code as debt.

---

### Backend Standards

Located in `.maister/docs/standards/backend/`

#### API Design (`standards/backend/api.md`)
RESTful resource-based URLs with proper HTTP methods, consistent lowercase naming, versioning for breaking changes, plural nouns for resources, limited URL nesting (2-3 levels), query parameters for filtering/sorting/pagination, proper HTTP status codes (200/201/400/404/500), and rate-limit response headers.

#### Models (`standards/backend/models.md`)
Singular model names with plural tables (or framework convention), created/updated timestamps for auditing, database-level constraints (NOT NULL, UNIQUE, foreign keys), appropriate data types, indexed foreign keys and frequently queried fields, multi-layer validation (model + database), clear relationships with cascade behaviors, and practical normalization balanced against query performance.

#### Queries (`standards/backend/queries.md`)
Parameterized queries always (never interpolate user input), avoid N+1 via eager loading or joins, select only needed columns (no SELECT *), index columns used in WHERE/JOIN/ORDER BY, wrap related operations in transactions, set query timeouts, and cache expensive or frequent queries.

#### Migrations (`standards/backend/migrations.md`)
Reversible migrations with rollback methods, small focused single-purpose changes, zero-downtime awareness with backward compatibility, separate schema and data migrations, careful indexing on large tables (concurrent options), descriptive names, and version-controlled migrations that are never modified after deployment.

---

### Frontend Standards

*Not initialized for this project. This is a backend-only Java/Spring Boot service. If frontend standards are needed later, you can:*
- *Add them manually using the docs-manager skill*
- *Run `/maister:standards-discover --scope=frontend` to auto-discover from the codebase*

---

### Testing Standards

Located in `.maister/docs/standards/testing/`

#### Test Writing (`standards/testing/test-writing.md`)
Test behavior not implementation (allow safe refactoring), descriptive test names explaining scenario and expectation (`shouldReturnErrorWhenUserNotFound`), mock external dependencies (DBs, APIs, services), keep unit tests fast (milliseconds), risk-based testing prioritization, balance coverage vs velocity, focus on critical paths and core business logic, and match edge-case depth to the code's risk profile.

---

## How to Use This Documentation

1. **Start Here**: Always read this INDEX.md first to understand what documentation exists
2. **Project Context**: Read relevant project documentation before starting work
3. **Standards**: Reference appropriate standards when writing code
4. **Keep Updated**: Update documentation when making significant changes
5. **Customize**: Adapt all documentation to your project's specific needs

## Updating Documentation

- Project documentation should be updated when goals, tech stack, or architecture changes
- Technical standards should be updated when team conventions evolve
- Always update INDEX.md when adding, removing, or significantly changing documentation
