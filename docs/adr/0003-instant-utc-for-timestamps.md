# 3. Instant (UTC) for audit timestamps

- Status: accepted
- Date: 2026-05-29

## Context

`coupons.created_at` and `coupon_redemptions.redeemed_at` are audit timestamps.
The service may run on multiple instances in arbitrary server time zones.

## Decision

Use `java.time.Instant` mapped to PostgreSQL `TIMESTAMPTZ`, with Hibernate's JDBC
time zone pinned to UTC (`spring.jpa.properties.hibernate.jdbc.time_zone: UTC`).

## Alternatives considered

- **`LocalDateTime` / `TIMESTAMP`** — rejected: no zone, so the same value means
  different instants depending on the server's zone. A redeploy to another zone
  silently shifts timestamps.
- **`ZonedDateTime`** — rejected: stores a full named zone the data doesn't need.
  On read, Hibernate reconstructs a zone from configuration, which can differ
  between instances.
- **`OffsetDateTime`** — practically equivalent to `Instant` here, but carries an
  offset that is always `+00:00`; `Instant` is the simpler, more idiomatic choice
  for a single-zone (UTC) model.

## Consequences

- Timestamps are unambiguous everywhere and survive a redeploy to any zone.
- Display-zone conversion, if ever needed, happens at the presentation edge, not
  in storage.
