# Evaluation Criteria and Evidence Map

## 1. Planning and Architecture

**Mapped requirements:** TR-001 through TR-003, TR-005, TR-012, TR-017 through TR-018, TR-020

**Evidence to provide:**

- Architecture document showing the modular monolith, module boundaries, and dependency direction.
- Requirements traceability for FR-001 through FR-022 and TR-001 through TR-020.
- Gradle Groovy build, Java 25 toolchain, and Spring Boot plugin configuration.
- Documented lifecycle, module, and integration assumptions.
- Liquibase and domain design decisions recorded in the AI working journal.

**Quality criteria:** architecture is implemented consistently; proposed Kafka or external messaging does not appear to be completed without evidence.

## 2. Service and API Design

**Mapped requirements:** FR-001 through FR-022; TR-004 through TR-007, TR-012, TR-013-TR-014

**Evidence to provide:**

- Versioned REST controllers, service interfaces/classes, and DTOs under `/api/v1/**`.
- Submission, retrieval, lifecycle, workload, and manager reporting endpoints.
- Request validation, centralized exceptions, stable status codes, and documented OpenAPI schemas.
- Clear separation between transport, application, and domain responsibilities.

**Quality criteria:** endpoints are RESTful, transactional behavior is explicit, and no direct repository access leaks through controllers.

## 3. Clean Architecture

**Mapped requirements:** FR-005 through FR-015, TR-006 through TR-011, TR-17

**Evidence to provide:**

- Package structure separating API, application, domain, infrastructure, and configuration concerns.
- Central lifecycle-transition rules rather than scattered status `if` statements.
- Repositories/adapters used behind application interfaces where practical.
- Domain events emitted after successful transactions, if implemented.
- Readable services and no cyclic package or dependency violations.

**Quality criteria:** framework concerns do not control domain state transitions; unit tests prove domain behavior independently of HTTP and JPA.

## 4. Test Automation

**Mapped requirements:** TR-015 through TR-016 and acceptance tests for every FR/TR requirement

**Evidence to provide:**

- JUnit 5 unit tests for lifecycle transitions, validation, money rules, and services.
- Spring context, MockMvc, Security, JPA/H2, and Liquibase integration tests.
- Gradle `clean test` and `clean build` success reports.
- JaCoCo HTML/XML coverage generated under `build/reports/jacoco/test`.
- Failure, rollback, stale-update, unauthorized, and not-found scenarios.

**Quality criteria:** tests are deterministic, use the Gradle wrapper, execute under Java 25, and cover observable behavior rather than implementation details.

## 5. Security and Code Quality

**Mapped requirements:** FR-002 through FR-014; TR-007, TR-013-TR-014, TR-019

**Evidence to provide:**

- Authentication for protected `/api/v1/**` endpoints and public health/documentation configuration.
- Authorization for CLAIMANT, CLAIMS_OFFICER, and MANAGER roles.
- Record-ownership checks and market/team scoping.
- Central exception handling that avoids internal implementation disclosure.
- Structured logs with correlation and actor context but no sensitive payload or credentials.
- Gradle build verification and no preview Java features.

**Quality criteria:** least-privilege behavior is demonstrated; cross-user access, invalid roles, and anonymous access receive documented responses.

## 6. Data and Integration

**Mapped requirements:** FR-001 through FR-020, TR-008 through TR-011, TR-017 through TR-018

**Evidence to provide:**

- Liquibase-managed H2 schema, with JPA schema generation disabled.
- JPA entities/repositories and transaction boundaries for claims, assignments, reviews, settlements, and status history.
- Optimistic locking evidence if implemented.
- Domain-event design and implementation evidence if selected.
- Kafka evidence only if the proposed architecture is actually implemented or contract-tested; Kafka is not mandatory for this phase.
- Reproducible migration and aggregation test data.

**Quality criteria:** data writes are atomic, migrations are repeatable, concurrent updates are handled, and reporting uses agreed outstanding-liability rules.

## 7. Functional Completeness

**Mapped requirements:** FR-001 through FR-022

**Evidence to provide:**

- Claimant submission, detail, history, status tracking, and additional-information flows.
- Officer queue, assignment, workload, review, approval, rejection, and settlement flows.
- Manager totals, outstanding claims, status/officer grouping, liability, workload, and performance metrics.
- Lifecycle-history and illegal-transition tests.
- Six-market and motor/property scope identified in records or test data.

**Quality criteria:** every P0 requirement has an implemented endpoint or a documented, explicitly unresolved dependency before implementation starts. P1/P2 items are not silently misrepresented as delivered.

## 8. AI Collaboration

**Mapped requirements:** TR-020

**Evidence to provide:**

- `AI_WORKING_JOURNAL.md` containing session date, AI role, decisions, files changed, and validation commands.
- Journal entries distinguish implementation evidence from assumptions and proposed features.
- Actual Java, Gradle, test, H2, Liquibase, startup, and health results.
- Git status and suggested commit are reported without claiming commits were created.
- Contradictions, ambiguities, unresolved questions, and fixes are recorded.

**Quality criteria:** the journal is specific, traceable, and never fabricates execution results or application history.

## Explicit Assessment vs. Proposed Features

### Explicit baseline requirements

- Java 25 and Gradle build exclusivity.
- Spring Boot modular-monolith backend.
- H2, Liquibase, REST, validation, security, tests, API documentation, logging, and AI journal.
- All FR-001 through FR-022 business capabilities.
- The listed evaluation categories.

### Proposed implementation details

- URI `/api/v1` versioning is a reasonable initial scheme.
- JPA optimistic locking is proposed for safe concurrency.
- Internal domain events are proposed for decoupling and audit integration.
- Kafka is an architecture option, not an immediately completed mandatory requirement.
- External identity-provider integration is not assumed; a local assessment authentication mechanism may be used.

## Requirement Coverage Matrix

| Category | Primary requirements | Minimum evidence |
|---|---|---|
| Planning and Architecture | TR-001 through TR-003, TR-005, TR-009, TR-012, TR-017 through TR-020 | Architecture, requirements, build and migration evidence |
| Service and API Design | FR-001 through FR-022, TR-004 through TR-007, TR-012-TR-014 | REST/DTO/OpenAPI and HTTP contract tests |
| Clean Architecture | FR-005 through FR-015, TR-006 through TR-011, TR-017 | Package separation, lifecycle domain rules, transaction boundaries |
| Test Automation | TR-015 through TR-016, all FR acceptance criteria | JUnit/Mockito, Spring/H2/Liquibase/MockMvc tests, JaCoCo |
| Security and Code Quality | FR-002 through FR-014, TR-007, TR-013-TR-014, TR-019 | Authentication, RBAC, ownership scope, logging, exception contracts |
| Data and Integration | FR-001 through FR-020, TR-008 through TR-011, TR-017 through TR-018 | JPA, Liquibase, H2, transaction, migration and optional Kafka evidence |
| Functional Completeness | FR-001 through FR-022 | Working claimant/officer/manager flows and lifecycle/report tests |
| AI Collaboration | TR-020 | Verified journal and traceable AI development history |

## Ambiguities and Open Business Decisions

1. The lifecycle state names and allowed transitions are not fully specified.
2. The exact rule for making a claim outstanding is not defined.
3. Outstanding liability may use approved amount, estimate, reserve, or another accounting basis.
4. Currency handling across six markets is unresolved.
5. Officer assignment permissions and reassignment rules are not specified.
6. Settlement permitted amount and override rules are not defined.
7. Team structure and manager market/team authorization scopes are not specified.
8. Performance metric formulas and reporting periods are not defined.
9. Authentication identity source and production role provisioning are not defined.
10. Kafka is referenced through TR-018 but no broker topics, contracts, or delivery semantics are specified.