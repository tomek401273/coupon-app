# Development Roadmap

This roadmap outlines the planned features and development phases for **coupon-app**.

## Phase 1: MVP (Minimum Viable Product)
**Timeline**: Initial deliverable for the recruitment exercise.

- [ ] **Project skeleton** — Spring Boot project, Maven/Gradle build, PostgreSQL configuration, baseline package structure. `[Effort: S]`
- [ ] **Coupon domain model** — `Coupon` (code, country, max uses, current uses, created at) and `CouponRedemption` (coupon, user, country). `[Effort: S]`
- [ ] **Persistence layer** — JPA repositories + Liquibase changelog for the `coupons` and `coupon_redemptions` tables (incl. functional unique index on `lower(code)`). `[Effort: S]`
- [ ] **Create coupon endpoint** — `POST /coupons` with validation (unique code, sensible bounds). `[Effort: S]`
- [ ] **Lookup coupon endpoint** — `GET /coupons/{code}` returning current state. `[Effort: S]`
- [ ] **Redeem coupon endpoint** — `POST /coupons/{code}/redemptions` with atomic usage increment, IP-based country check, per-user single-use, and distinct error responses (not found / exhausted / wrong country / already used). `[Effort: M]`
- [ ] **Error handling** — `@ControllerAdvice` with consistent error response shape (problem-details style). `[Effort: S]`
- [ ] **Tests** — unit tests for domain rules, integration tests for the REST + DB path. `[Effort: M]`
- [ ] **README** — how to run, how to test, how to call the API (curl examples). `[Effort: S]`

## Phase 2: Polish (if time allows)
**Timeline**: Optional improvements before submission.

- [ ] **List/filter coupons** — `GET /coupons` with paging and basic filtering. `[Effort: S]`
- [ ] **OpenAPI spec** — springdoc-openapi for auto-generated API docs. `[Effort: S]`
- [ ] **Concurrency tests** — verify atomic redemption under concurrent requests. `[Effort: M]`
- [ ] **Containerization** — Dockerfile + docker-compose with PostgreSQL for one-command bring-up. `[Effort: S]`

## Future Enhancements (Out of Scope for the Exercise)
- [ ] **Per-user redemption limits** — track who redeemed which coupon.
- [ ] **Coupon campaigns / batches** — issue many codes from one template.
- [ ] **Order/cart integration** — apply coupon discount to an order total.
- [ ] **Admin authentication** — secure write endpoints.
- [ ] **Audit log** — full history of state transitions.

---
**Effort Scale**: `S`: a few hours | `M`: a day | `L`: multi-day
