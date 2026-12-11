# Insurance Claims Management Backend

A Java 25 and Spring Boot backend for managing motor and property insurance claims across six APAC markets. The project is designed as a modular monolith and is intended to demonstrate claim submission, review, assignment, workflow, reporting, security, persistence and test automation.

## Business Problem

Claimants currently submit claims by phone or email, while claims officers manage work through spreadsheets. This makes outstanding work, claim status, officer workload and financial liability difficult to track consistently.

The application provides a single backend for:

- Claimants to submit claims and respond to additional-information requests
- Claims officers to assign, review and process claims
- Managers to monitor claim volume, workload and estimated liability

## Project Overview

- Single executable Spring Boot JAR
- Modular-monolith architecture with package-by-feature organization
- REST API versioned under `/api/v1`
- H2 in-memory database for local development and tests
- Liquibase-managed database schema
- Spring Data JPA persistence
- Spring Security role-based authorization
- Springdoc OpenAPI and Swagger UI
- JUnit 5, Mockito, Spring Boot Test, MockMvc and JaCoCo

## Technology Stack

| Area | Technology |
|---|---|
| Language/runtime | Java 25 |
| Framework | Spring Boot 4.0.0 |
| Build | Gradle 9.9.4 wrapper, Groovy DSL |
| Web | Spring MVC / Spring Web |
| Persistence | Spring Data JPA |
| Database | H2 in-memory |
| Schema migration | Liquibase |
| Security | Spring Security, HTTP Basic for local assessment |
| API documentation | Springdoc OpenAPI 3.0.0 |
| Testing | JUnit 5, Mockito, Spring Boot Test, Spring Security Test, MockMvc |
| Coverage | JaCoCo 0.8.14 |

## Architecture

The application is deployed as one JAR and organized as package-by-feature modules rather than microservices.

```mermaid
flowchart LR
    Client[Claimant / Officer / Manager] --> API[REST API]
    API --> Claims[Claims Management]
    API --> Workflow[Claims Workflow]
    API --> Reporting[Reporting and Analytics]
    API --> Security[Security]
    Claims --> JPA[Spring Data JPA]
    Workflow --> JPA
    Reporting --> JPA
    JPA --> H2[(H2 Database)]
    H2 --> Liquibase[Liquibase Migrations]
```

### Module Responsibilities

- `api/controller`: REST controllers and HTTP DTO orchestration
- `claim/entity`: JPA domain entities
- `claim/repository`: Spring Data repositories
- `claim/service`: submission, retrieval and assignment application services
- `workflow/service`: lifecycle and additional-information workflows
- `reporting/service`: dashboard summary, workload and liability calculations
- `reporting/repository`: aggregated read queries
- `config`: security and centralized exception handling

Kafka is an architectural option in the ADRs, but it is not implemented or required for this project.

## Database Design

Liquibase owns schema initialization and migrations. JPA schema generation is disabled.

Main tables:

- `claims`
- `claimants`
- `claims_officers`
- `claim_status_history`
- `additional_information_requests`

The Liquibase changelogs are located in:

```text
src/main/resources/db/changelog/
```

Design details:

- `Claim.id` and related entity identifiers use UUID values
- `Claim.version` uses JPA `@Version`
- Monetary values use `NUMERIC(19,4)` and Java `BigDecimal`
- Unique constraints include claim number and officer email/code
- Check constraints validate claim type, status and non-negative liabilities/amounts
- Foreign keys connect status history and additional-information records to claims
- Indexes support status, claimant, market/status, officer and audit queries

## Claims Lifecycle

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED
    SUBMITTED --> UNDER_REVIEW
    UNDER_REVIEW --> MORE_INFO_REQUIRED
    MORE_INFO_REQUIRED --> UNDER_REVIEW
    UNDER_REVIEW --> APPROVED
    UNDER_REVIEW --> REJECTED
    APPROVED --> SETTLED
    REJECTED --> [*]
    SETTLED --> [*]
```

Status transitions are centralized in `ClaimWorkflowService`. Rejected and settled claims are terminal for workflow operations.

## Security Architecture

The local implementation provides HTTP Basic authentication and in-memory users:

| Username | Password | Role |
|---|---|---|
| `claimant1` | `password` | `CLAIMANT` |
| `officer1` | `password` | `CLAIMS_OFFICER` |
| `manager1` | `password` | `MANAGER` |

Public endpoints:

- `/health`
- `/swagger-ui/**`
- `/swagger-ui.html`
- `/v3/api-docs/**`
- `/h2-console/**`

Protected endpoints require authentication and role checks. Claims-officer and manager operations use method-level authorization. In-memory users and HTTP Basic are local demonstration security, not production identity management.

## REST API Contracts

All APIs use `/api/v1`.

### Claims

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| POST | `/api/v1/claims` | CLAIMANT | Submit claim |
| GET | `/api/v1/claims/{id}` | CLAIMANT/OFFICER/MANAGER | Retrieve claim |
| GET | `/api/v1/claims/{id}/status` | CLAIMANT/OFFICER/MANAGER | Track current status |
| GET | `/api/v1/claims` | CLAIMANT/OFFICER/MANAGER | Filter and paginate claims |
| PATCH | `/api/v1/claims/{id}/assign` | OFFICER/MANAGER | Assign officer |
| PATCH | `/api/v1/claims/{id}/status` | OFFICER/MANAGER | Apply lifecycle transition |
| POST | `/api/v1/claims/{id}/information-requests` | OFFICER/MANAGER | Request additional information |
| POST | `/api/v1/claims/{id}/information-responses` | CLAIMANT | Submit additional information |

### Dashboard

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| GET | `/api/v1/dashboard/summary` | MANAGER | Status and total counts |
| GET | `/api/v1/dashboard/workload` | MANAGER | Claims grouped by officer |
| GET | `/api/v1/dashboard/liability` | MANAGER | Estimated liability grouped by currency |

### Example Requests

Submit a claim:

```http
POST /api/v1/claims
Authorization: Basic claimant1 password
Content-Type: application/json

{
  "market": "SG",
  "currency": "SGD",
  "claimType": "MOTOR",
  "incidentDate": "2026-12-10",
  "description": "Vehicle collision at an intersection",
  "claimedAmount": 12500.1234,
  "estimatedLiability": 11800.5000
}
```

Assign an officer:

```http
PATCH /api/v1/claims/{claim-id}/assign
Authorization: Basic officer1 password
Content-Type: application/json

{
  "officerId": "OFFICER-101"
}
```

Change status:

```http
PATCH /api/v1/claims/{claim-id}/status
Authorization: Basic officer1 password
Content-Type: application/json

{
  "status": "UNDER_REVIEW",
  "reason": "Assessment started",
  "actorId": "officer1"
}
```

Request additional information:

```http
POST /api/v1/claims/{claim-id}/information-requests
Authorization: Basic officer1 password
Content-Type: application/json

{
  "requestDetails": "Please provide the police report",
  "requestedBy": "officer1"
}
```

Submit additional information:

```http
POST /api/v1/claims/{claim-id}/information-responses
Authorization: Basic claimant1 password
Content-Type: application/json

{
  "responseDetails": "The police report is attached"
}
```

List/filter claims:

```http
GET /api/v1/claims?claimantId=claimant-1&status=UNDER_REVIEW&market=SG&page=0&size=20
```

Dashboard:

```http
GET /api/v1/dashboard/summary
Authorization: Basic manager1 password
```

## Local Startup

Requirements:

- Java 25 JDK
- Windows PowerShell or Linux/macOS shell
- Gradle wrapper is included

Windows:

```powershell
$env:JAVA_HOME="C:\path\to\jdk-25"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat bootRun
```

Linux/macOS:

```shell
export JAVA_HOME=/path/to/jdk-25
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew bootRun
```

URLs:

- Health: `http://localhost:8080/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI: `http://localhost:8080/v3/api-docs`
- H2 console: `http://localhost:8080/h2-console`

## Testing

Windows:

```powershell
.\gradlew.bat clean test
.\gradlew.bat jacocoTestReport
.\gradlew.bat jacocoTestCoverageVerification
.\gradlew.bat clean build
```

Linux/macOS:

```shell
./gradlew clean test
./gradlew jacocoTestReport
./gradlew jacocoTestCoverageVerification
./gradlew clean build
```

JaCoCo reports:

- HTML: `build/reports/jacoco/test/html/index.html`
- XML: `build/reports/jacoco/test/jacocoTestReport.xml`

The build configures a minimum 80% overall line-coverage rule for JaCoCo verification.

## REST vs Kafka

REST is implemented for synchronous API operations. Kafka and domain event infrastructure are not implemented. The architecture records an ADR for future Kafka use with an outbox, at-least-once delivery and idempotent consumers. It should not be described as active project infrastructure.

## Known Limitations

- H2 is in-memory and data is lost when the application stops
- Authentication uses local in-memory users instead of an identity provider
- Claim ownership and market/team authorization are not fully enforced across every endpoint
- Kafka and the transactional outbox are documented but not implemented
- Approval, rejection and settlement lifecycle paths exist in the state model but dedicated review/settlement aggregates and APIs are incomplete
- Exact six-market codes and team mappings are not finalized
- Outstanding liability is grouped by currency but no currency conversion is performed
- H2 console and Swagger UI are enabled for local assessment use
- Team performance metrics are not implemented
- Status history and additional-information request entities exist, but business logic for review and settlement is not complete

## Future Improvements

- Integrate OIDC/JWT authentication and external identity provisioning
- Add row-level claim ownership and market/team authorization policies
- Add dedicated review, approval, rejection and settlement transactions
- Implement team and officer performance projections
- Add a transactional outbox and Kafka producer/consumer contracts
- Replace H2 with a production-capable relational database
- Add currency conversion rates and liability accounting rules
- Add audit logs and correlation-ID middleware
- Split reporting projections from transaction entities
- Enforce and test detailed API ownership policies

## Documentation and Architecture References

- `ARCHITECTURE.md`
- `REQUIREMENTS.md`
- `EVALUATION_CRITERIA.md`
- `AI_WORKING_JOURNAL.md`
- `docs/adr/ADR-001-modular-monolith.md`
- `docs/adr/ADR-002-rest-vs-kafka.md`
- `docs/adr/ADR-003-database-selection.md`
- `docs/adr/ADR-004-security-strategy.md`
- `docs/adr/ADR-005-java25-gradle.md`

## AI Collaboration Evidence

- `AI_INTERACTION_HISTORY.md` — summarized AI interaction history starting at the Gradle dependency-management request
- `AI_WORKING_JOURNAL.md` — implementation and verification journal
- `ASSESSMENT_EVALUATION_REPORT.md` — independent assessment report

The interaction history distinguishes reconstructed user/AI summaries from verified Git commits and executed validation evidence.