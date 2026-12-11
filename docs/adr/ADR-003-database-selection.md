# ADR-003: H2 with Liquibase and Spring Data JPA

- Status: Accepted for local/test assessment
- Date: 2026-12-11

## Context

The project requires a local database and reproducible migrations. A production database vendor is not specified.

## Decision

Use H2 in-memory for development and tests, Spring Data JPA for persistence, and Liquibase for all schema evolution. JPA DDL generation is disabled.

## Alternatives

- Hibernate DDL generation: rejected because it bypasses reviewable migration history.
- PostgreSQL only: not selected because it is not specified and would add local infrastructure requirements.

## Consequences

- H2 and Liquibase provide fast reproducible tests.
- Liquibase migration IDs and vendor compatibility must be maintained.
- A production database remains to be selected and H2 dialect assumptions must not leak into domain logic.
- Money is stored as numeric decimal values and aggregation uses BigDecimal or database decimal arithmetic.

## Evaluation Mapping

Data and Integration, Planning and Architecture, Clean Architecture, and Test Automation.
