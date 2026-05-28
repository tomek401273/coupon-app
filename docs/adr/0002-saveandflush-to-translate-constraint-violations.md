# 2. saveAndFlush to translate constraint violations

- Status: accepted
- Date: 2026-05-29

## Context

Two uniqueness rules are enforced in the database, not in application code:

- the case-insensitive coupon code (functional unique index on `lower(code)`),
- one use per user (`UNIQUE (coupon_id, user_id)`).

When a rule is violated we want a specific 4xx response (`409 DUPLICATE_CODE` /
`409 COUPON_ALREADY_USED`), not a generic `500`.

## Decision

Insert with `saveAndFlush` inside a `try/catch (DataIntegrityViolationException)`
and rethrow a domain exception. Flushing forces the INSERT to hit the database
immediately, so the constraint violation surfaces inside the `try` block where we
can translate it.

## Alternatives considered

- **Plain `save`** — rejected: the INSERT is deferred until transaction commit,
  which happens after the method returns. The exception escapes the `try/catch`
  and maps to `500`.
- **Pre-check with a SELECT** — rejected: introduces a TOCTOU race; the database
  constraint is still needed as the real guard, so the SELECT is redundant work.

## Consequences

- The database remains the single source of truth for uniqueness; no race window.
- Errors are translated at the point of failure, keeping the `@Transactional`
  boundary intact (flush is not commit — the transaction can still roll back).
