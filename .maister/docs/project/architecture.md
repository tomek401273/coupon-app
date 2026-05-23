# System Architecture

## Overview
**coupon-app** is a single-process Spring Boot service exposing a REST API for coupon management,
backed by a PostgreSQL database. It follows a conventional layered architecture
(Controller → Service → Repository → Database), with IP geolocation isolated behind an interface.

## Architecture Pattern
**Pattern**: Layered monolith with REST API and JPA persistence.

- The **API layer** handles HTTP, request validation, DTO mapping, and error translation.
- The **service layer** owns business rules (country check, per-user uniqueness, atomic usage
  increment) and transaction boundaries.
- The **persistence layer** (Spring Data JPA) provides lookups and the atomic conditional update used
  for redemption.
- The **domain model** is a small set of JPA entities (`Coupon`, `CouponRedemption`).

## System Structure (`com.example.coupon`)

### `api`
- **Purpose**: REST controllers, request/response DTOs (records), and a `@RestControllerAdvice`
  returning RFC 7807 `ProblemDetail` responses.
- **Key files**: `CouponController`, `dto/CreateCouponRequest`, `dto/RedeemRequest`,
  `dto/CouponResponse`, `dto/RedemptionResponse`, `GlobalExceptionHandler`.

### `service`
- **Purpose**: Business rules and transactions; translates domain conditions into typed exceptions.
- **Key files**: `CouponService`.

### `domain`
- **Purpose**: JPA entities and domain exceptions.
- **Key files**: `Coupon`, `CouponRedemption`, and `exception/` (`CouponNotFoundException`,
  `CouponExhaustedException`, `CountryNotAllowedException`, `CouponAlreadyUsedException`,
  `DuplicateCouponCodeException`).

### `repository`
- **Purpose**: Spring Data JPA repositories, including the atomic increment query.
- **Key files**: `CouponRepository` (`findByCodeIgnoreCase`, `incrementUsageIfAvailable`),
  `CouponRedemptionRepository`.

### `geo`
- **Purpose**: IP-to-country resolution behind an interface.
- **Key files**: `GeoLocationService`, `IpApiGeoLocationService` (ip-api.com via `RestClient`),
  `ClientIpResolver` (`X-Forwarded-For` aware).

### `config`
- **Key files**: `CouponGeoProperties` (`coupon.geo.*`).

## Data Flow (redemption)

```
POST /api/v1/coupons/{code}/redemptions  {userId}
  → CouponController (resolve client IP, validate body)
    → CouponService.redeem  (@Transactional)
        1. findByCodeIgnoreCase           → 404 if absent
        2. resolveCountry(ip) vs coupon   → 403 if mismatch
        3. insert CouponRedemption        → 409 if (coupon_id,user_id) duplicate
        4. incrementUsageIfAvailable      → 409 if 0 rows (exhausted; rolls back step 3)
        5. re-read coupon
  ← RedemptionResponse (200)
```

## External Integrations
- **PostgreSQL** — sole external datastore, via JDBC + JPA.
- **ip-api.com** — free IP geolocation, called over HTTP with timeouts and a fallback country.
- No auth provider, message broker, or cache in scope.

## Database Schema
Managed by Liquibase (`src/main/resources/db/changelog/`).

**`coupons`**

| Column | Type | Notes |
|--------|------|-------|
| `id` | `bigint` (identity) | PK |
| `code` | `varchar(64)` | unique on `lower(code)` (functional index) |
| `country` | `varchar(2)` | ISO 3166-1 alpha-2 |
| `max_uses` | `int` | `CHECK (max_uses > 0)` |
| `current_uses` | `int` | default 0; `CHECK (0 <= current_uses <= max_uses)` |
| `created_at` | `timestamptz` | default `now()` |

**`coupon_redemptions`**

| Column | Type | Notes |
|--------|------|-------|
| `id` | `bigint` (identity) | PK |
| `coupon_id` | `bigint` | FK → `coupons(id)`, indexed |
| `user_id` | `varchar(128)` | |
| `country` | `varchar(2)` | country at redemption time |
| `redeemed_at` | `timestamptz` | default `now()` |
| | | `UNIQUE (coupon_id, user_id)` |

## Concurrency Strategy
Redemption uses a guarded, atomic SQL update —
`UPDATE coupons SET current_uses = current_uses + 1 WHERE id = ? AND current_uses < max_uses` — and
checks the affected-row count. This enforces "first come, first served" correctly under concurrent
requests and across multiple instances, without read-modify-write races or row-lock contention.
Per-user single use is enforced by the `UNIQUE (coupon_id, user_id)` constraint.

## Configuration
- `application.yml` — datasource (env-overridable), JPA (`ddl-auto: validate`, `open-in-view: false`),
  Liquibase changelog location, `coupon.geo.*` (base URL, timeouts, fallback country).
- No secrets committed; credentials come from environment variables.

## Deployment
Local: `docker-compose up -d` (PostgreSQL) + `./mvnw spring-boot:run`, or the multi-stage `Dockerfile`.
Integration tests use Testcontainers to start an ephemeral PostgreSQL.

---
*Reflects the implemented service as of 2026-05-23.*
