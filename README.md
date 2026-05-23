# coupon-app

A REST service for managing discount coupons, built with Java 21 and Spring Boot 3. It supports
creating coupons and registering coupon usage by users, with correct behaviour under a multithreaded,
multi-instance production environment.

## Features

| Capability | Endpoint |
|------------|----------|
| Create a coupon (no authentication) | `POST /api/v1/coupons` |
| Register a coupon usage by a user | `POST /api/v1/coupons/{code}/redemptions` |

A coupon has: a unique **code**, a **creation date**, a **maximum number of uses**, the **current
number of uses**, and a target **country**.

Business rules implemented:

- **Case-insensitive unique codes** — `WIOSNA` and `wiosna` are the same coupon.
- **Usage limit, first-come-first-served** — enforced atomically so the cap is never exceeded under
  concurrency.
- **Country restriction by IP** — the requester's country is resolved from their IP via a free
  geolocation API; redemption is rejected if it does not match the coupon's country.
- **One use per user** — a user may redeem a given coupon only once (the redemption request carries a
  user identifier).
- **Clear, distinct outcomes** — coupon not found, exhausted, disallowed country, and already-used are
  each reported with a specific HTTP status and a machine-readable error code.

## Tech stack

- Java 21, Spring Boot 3.4 (Web MVC, Data JPA, Validation)
- PostgreSQL 16, schema managed by Liquibase
- Testcontainers (real PostgreSQL) for integration tests; JUnit 5, AssertJ, Mockito
- springdoc-openapi (Swagger UI)
- Maven (wrapper included); Spotless + google-java-format

## Running locally

Requires Docker (for PostgreSQL) and JDK 21+.

```bash
# 1. Start PostgreSQL
docker-compose up -d

# 2. Run the service
./mvnw spring-boot:run
```

The API is then available at `http://localhost:8080`, with interactive docs at
`http://localhost:8080/swagger-ui.html`.

Datasource settings have local defaults and can be overridden with `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.

### Geolocation and local testing

Country is resolved from the client IP using [ip-api.com](http://ip-api.com) (free, no key). Because
loopback/private addresses cannot be geolocated, requests from such addresses fall back to
`COUPON_GEO_FALLBACK_COUNTRY` (default `PL`), so the service is usable locally without spoofing an IP.
Behind a proxy/load balancer the first hop of `X-Forwarded-For` is used.

## Testing

```bash
./mvnw verify
```

This runs unit tests (`CouponServiceTest`), the web-layer test (`CouponControllerTest`), and
integration tests against a real PostgreSQL started by Testcontainers — including
`CouponConcurrencyIT`, which fires 200 concurrent redemptions at a coupon with 50 uses and asserts
that **exactly 50** succeed and the counter ends at 50.

Code formatting:

```bash
./mvnw spotless:check    # verify formatting
./mvnw spotless:apply    # auto-format
```

## API examples

Create a coupon:

```bash
curl -i -X POST localhost:8080/api/v1/coupons \
  -H 'Content-Type: application/json' \
  -d '{"code":"WIOSNA","country":"PL","maxUses":2}'
# 201 Created
```

Redeem it (the `X-Forwarded-For` header drives the country check when set):

```bash
curl -i -X POST localhost:8080/api/v1/coupons/wiosna/redemptions \
  -H 'Content-Type: application/json' \
  -d '{"userId":"user-1"}'
# 200 OK -> {"code":"WIOSNA","userId":"user-1","country":"PL","currentUses":1,"maxUses":2,"remainingUses":1}
```

Error responses are RFC 7807 problem details with a stable `code`, e.g.:

```json
{ "title": "Coupon exhausted", "status": 409, "detail": "...", "code": "COUPON_EXHAUSTED" }
```

| Situation | HTTP status | `code` |
|-----------|-------------|--------|
| Unknown coupon code | 404 | `COUPON_NOT_FOUND` |
| Request from a disallowed country | 403 | `COUNTRY_NOT_ALLOWED` |
| Coupon reached its max uses | 409 | `COUPON_EXHAUSTED` |
| User already redeemed this coupon | 409 | `COUPON_ALREADY_USED` |
| Duplicate code on create | 409 | `DUPLICATE_CODE` |
| Invalid request body | 400 | `VALIDATION_FAILED` |

## Design notes

- **Concurrency (the core requirement).** Redemption claims a use with a single guarded statement —
  `UPDATE coupons SET current_uses = current_uses + 1 WHERE id = ? AND current_uses < max_uses` (see
  `CouponRepository.incrementUsageIfAvailable`). The database evaluates the guard and the increment
  atomically, so the limit holds under concurrent requests and across multiple application instances,
  with no read-modify-write race and no lock contention beyond the single row. If it affects 0 rows,
  the coupon is exhausted.
- **One use per user.** Enforced by a `UNIQUE (coupon_id, user_id)` constraint; the database rejects a
  duplicate redemption atomically. The redemption row and the counter increment happen in one
  transaction, so they stay consistent (an exhausted coupon rolls back the inserted redemption row).
- **Case-insensitive codes.** A unique functional index on `lower(code)` is the source of truth;
  lookups use `findByCodeIgnoreCase`.
- **Geolocation is abstracted** behind `GeoLocationService`, so it is mockable in tests and the
  provider can be swapped without touching business logic.
- **Layering.** `api` (controllers, DTOs, error handling) → `service` (business rules, transactions) →
  `repository`/`domain` (persistence). DTOs are records; entities never leak past the API boundary.

## Notes on a very new JDK / Docker

The project targets Java 21 and builds cleanly on JDK 21–24. On JDK 25 (and with Docker Engine 29+,
whose minimum API version is 1.40), the test run needs two extra JVM flags, supplied via the
overridable `test.argLine` property:

```bash
./mvnw verify -Dtest.argLine="-Dnet.bytebuddy.experimental=true -Dapi.version=1.44"
```

- `net.bytebuddy.experimental=true` lets Hibernate's ByteBuddy run on a JDK newer than it officially
  supports.
- `api.version=1.44` makes Testcontainers' Docker client negotiate an API version accepted by a very
  new Docker daemon.

On JDK 21 with a typical Docker version, plain `./mvnw verify` is enough.
