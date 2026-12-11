# ADR-002: REST for Synchronous Operations and Kafka as an Optional Integration

- Status: Accepted for REST; Kafka deferred
- Date: 2026-12-11

## Context

Clients require immediate submission, retrieval, workflow, and reporting responses. External event consumers are not yet specified. TR-017 proposes domain events and TR-018 proposes Kafka architecture, but neither is confirmed as a local runtime dependency.

## Decision

Use REST for all synchronous API operations. Publish domain events through an in-process event abstraction after transaction commit. Defer Kafka broker runtime integration. If Kafka is enabled later, use a transactional outbox and at-least-once delivery.

## Alternatives

- Kafka for command processing: rejected because it would weaken immediate API consistency and require infrastructure absent in the baseline.
- Direct external HTTP calls inside claim transactions: rejected due to latency and partial failure risks.

## Consequences

- REST provides clear request/response behavior and easier assessment testing.
- In-process events do not survive process restart.
- Outbox and Kafka add complexity and are explicitly proposed future work.
- Consumers must be idempotent and use event IDs.

## Evaluation Mapping

Planning and Architecture, Service/API Design, Data and Integration, and AI Collaboration.
