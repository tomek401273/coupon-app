# coupon-app

REST service for managing discount coupons, built with Java 21 and Spring Boot 3.
It supports creating coupons and registering coupon usage by users, and behaves
correctly under concurrent, multi-instance load.

## Architecture

Layered Spring Boot monolith on top of PostgreSQL:

```
HTTP ──> api (controllers, DTOs, error handling)
          └─> service (business rules, transactions)
                └─> repository / domain (JPA persistence) ──> PostgreSQL
          geo (IP -> country lookup, external API)
```

- **api** — REST endpoints, request/response DTOs, RFC 7807 error mapping.
- **service** — coupon creation and redemption logic, transaction boundaries.
- **repository / domain** — JPA entities and queries; schema managed by Liquibase.
- **geo** — resolves the requester's country from their IP via an external
  geolocation API, with caching and a fallback country.

Endpoints:

| Action | Endpoint |
|--------|----------|
| Create a coupon | `POST /api/v1/coupons` |
| List coupons | `GET /api/v1/coupons` |
| Redeem a coupon | `POST /api/v1/coupons/{code}/redemptions` |

## How to run

### Option A — everything in Docker (recommended)

Requires only Docker. Starts PostgreSQL and the app together:

```bash
docker compose up --build
```

The API is then available at `http://localhost:8080`, with interactive docs at
`http://localhost:8080/swagger-ui.html`.

Stop and remove containers:

```bash
docker compose down
```

### Option B — app from source, PostgreSQL in Docker

Requires Docker and JDK 21+.

```bash
# 1. Start only PostgreSQL
docker compose up -d db

# 2. Run the service from source
./mvnw spring-boot:run
```

### Tests

```bash
./mvnw verify
```

Runs unit, web-layer, and integration tests (integration tests start a real
PostgreSQL via Testcontainers, so Docker must be running).
