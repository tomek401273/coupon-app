# 4. IP geolocation behind an interface, with fallback

- Status: accepted
- Date: 2026-05-29

## Context

Redemption is restricted by the requester's country, resolved from their IP
address. The lookup uses a free third-party API (ip-api.com) — an external
dependency that can be slow, fail, or be unreachable, and that cannot resolve
loopback/private addresses (local development, internal calls).

## Decision

Define a `GeoLocationService` interface; implement it with `IpApiGeoLocationService`
(a `RestClient` call with configured connect/read timeouts). On a local/private
IP, a non-success response, a missing country, or any error, return a configurable
`fallback-country` instead of failing the request.

## Alternatives considered

- **Call the HTTP API directly from the service** — rejected: couples business
  logic to one provider and makes redemption logic hard to unit-test.
- **Hard-fail when the lookup fails** — rejected: an external outage would take
  down redemption entirely; graceful degradation to a fallback country is
  preferred for this use case.

## Consequences

- The provider can be swapped without touching business logic; tests mock the
  interface, and the HTTP client is covered separately with WireMock.
- The fallback is a deliberate availability-over-strictness trade-off. A natural
  next step under stricter requirements is a circuit breaker plus a short-lived
  per-IP cache on the lookup.
