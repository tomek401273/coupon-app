# 1. Atomic conditional UPDATE for the usage limit

- Status: accepted
- Date: 2026-05-29

## Context

A coupon has a `max_uses` cap. Redemptions arrive concurrently, from multiple
application instances, at up to thousands of requests per second. The cap must
never be exceeded ("first come, first served"), even under contention.

## Decision

Claim a use with a single guarded statement executed by the database:

```sql
UPDATE coupons SET current_uses = current_uses + 1
WHERE id = :id AND current_uses < max_uses
```

The guard and the increment are evaluated atomically in one statement
(`CouponRepository.incrementUsageIfAvailable`). It returns `1` when a use was
claimed and `0` when the coupon is already exhausted. The redemption row and the
increment run in one transaction, so they commit together or roll back together.

## Alternatives considered

- **SELECT then check in Java** — rejected: classic read-modify-write race,
  allows exceeding the cap.
- **Optimistic locking (`@Version`)** — correct, but degrades under high
  contention (retry storms) and adds retry plumbing.
- **Pessimistic locking (`SELECT ... FOR UPDATE`)** — correct, but serializes
  threads and holds a row lock for the whole transaction; unnecessary overhead.
- **Atomic conditional UPDATE (chosen)** — correct and cheapest: one round trip,
  a short row-level lock, no application-side retries.

## Consequences

- Correct under concurrency and across instances with no application coordination.
- `@Modifying(clearAutomatically = true)` clears the persistence context, so the
  in-memory entity is stale after the UPDATE; the counter is re-read with
  `findById` before building the response.
