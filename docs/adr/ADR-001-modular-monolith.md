# ADR-001: Modular Monolith Architecture

- Status: Accepted
- Date: 2026-12-11

## Context

The system has multiple insurance claim capabilities but limited evidence of independent operational scale. Microservices would add deployment, distributed-transaction, security, and observability complexity without a demonstrated need.

## Decision

Build and deploy one Spring Boot executable JAR using package-by-feature modules: claims management, workflow, officer assignment, reporting/analytics, security, and domain events.

## Alternatives

- Distributed microservices: rejected for this assessment due to premature infrastructure and distributed consistency complexity.
- Single flat package: rejected because it weakens boundaries and future extraction options.

## Consequences

- Positive: simple deployment, transactional consistency, shared schema, and clear assessment architecture.
- Negative: modules share one runtime and database; extraction requires later interface/service and deployment work.

## Evaluation Mapping

Planning and Architecture, Clean Architecture, and Service/API Design.
