# Project Vision

## Pitch
**coupon-app** is a backend coupon/voucher service that helps reviewers evaluating an Empik recruitment exercise see clean, idiomatic Spring Boot code by providing a small but realistic domain (coupon issuance, validation, and redemption) implemented with production-style conventions.

## Problem Statement
The exercise asks for a small backend service that demonstrates how the author designs APIs, models a domain, layers an application, persists data, and writes tests. The "coupon" domain is intentionally lightweight so the implementation choices — not the business complexity — are what's on display.

## Target Users
- **Primary**: Reviewers of the Empik recruitment task (engineering interviewers).
- **Secondary**: The author, as a reference for similar exercises in the future.

The service is not intended to serve real end users; it is built to be read, run locally, and discussed in an interview setting.

## Key Features
- Create a coupon (unique code, target country, maximum number of uses) — no authentication required.
- Register a coupon usage by a user (request carries the coupon code and a user identifier; the
  requester's country is derived from their IP).
- Enforce the business rules: case-insensitive unique codes, a hard usage cap on a
  first-come-first-served basis, country restriction by IP, and one use per user.
- Return a clear, distinct outcome for each failure: coupon not found, exhausted, disallowed country,
  or already used by that user.

## Success Criteria
- A reviewer can clone the repo, run `./mvnw spring-boot:run` (or equivalent), and exercise the API end-to-end against a real PostgreSQL instance.
- All happy-path and key edge-case behaviors are covered by tests.
- Layering, naming, validation, and error handling are consistent and easy to follow.
- README/docs explain how to run, test, and reason about the service.

## Differentiators
- **Realistic but bounded**: a small domain with real persistence, validation, and concurrency considerations — not a toy CRUD demo.
- **Clean conventions**: explicit standards for API shape, error handling, validation, and testing rather than ad-hoc choices.
- **Reviewer-friendly**: documentation and code structure optimized for being read and discussed, not for hypothetical scale.
