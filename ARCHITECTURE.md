# Insurance Claims Management Backend Architecture

## 1. Architecture Summary

The system is a modular monolith deployed as one executable JAR. It uses package-by-feature boundaries, Spring Boot, Java 25, Gradle Groovy DSL, Spring Data JPA, H2, and Liquibase.

- REST is synchronous and authoritative for API operations.
- Internal domain events decouple status and financial side effects. Kafka is proposed only for future external integration, not a mandatory runtime dependency.
- H2 is development/test storage. Liquibase is the schema authority.
- JWT or an external OIDC provider is the proposed production authentication direction. The current local assessment may use test users.

```mermaid
flowchart LR
    C[Claimant] --> API[Spring REST API]
    O[Claims Officer] --> API
    M[Manager] --> API
    API --> SEC[Security Module]
    API --> CM[Claims Management]
    API --> WF[Claims Workflow]
    API --> OA[Officer Assignment]
    API --> RA[Reporting and Analytics]
    CM --> EVT[Domain Events]
    WF --> EVT
    OA --> EVT
    RA --> DB[(H2 / JPA)]
    CM --> DB
    WF --> DB
    OA --> DB
    EVT -. future optional .-> K[Kafka Adapter]
```

## 2. Module Design

### 2.1 Claims Management

**Responsibilities:** claim submission, retrieval, claimant history, status tracking, additional-information exchange, and immutable status history.

**Owned packages:** `claim/entity`, `claim/repository`, `claim/service`, `claim/dto`, `api/controller`.

**Public application operations:** submit, retrieve, history, status, request or submit additional information.

**Boundaries:** It does not assign officers or calculate reporting metrics. It exposes application services/events to workflow modules.

### 2.2 Claims Workflow

**Responsibilities:** central lifecycle transition validation, review, approval, rejection, settlement, and workflow audit entries.

**States:** `SUBMITTED`, `ADDITIONAL_INFORMATION_REQUIRED`, `UNDER_REVIEW`, `APPROVED`, `REJECTED`, `SETTLED`.

**Invariants:** transitions and actor permissions are validated before writes; status/history updates are atomic; stale versions are rejected; terminal states cannot be reopened.

### 2.3 Officer Assignment

**Responsibilities:** incoming claim queue, officer assignment/reassignment, assigned workload, team scoping, and assignment history.

**Invariants:** an officer belongs to exactly one authorized team in a market scope; reassignment requires manager/officer authorization and a valid workflow state; assignment is audited.

### 2.4 Reporting and Analytics

**Responsibilities:** totals, outstanding claims, status/officer grouping, outstanding liability, team workload, and team performance metrics.

**Rules:** read-only queries; market/team filters are enforced by authorization; liability formulas are specified per currency and accounting policy; materialized views or projections may be introduced later but are not required initially.

### 2.5 Security

**Responsibilities:** authentication, three-role authorization, ownership, market/team authorization scopes, and centralized access-policy exceptions.

**Roles:** `CLAIMANT`, `CLAIMS_OFFICER`, `MANAGER`.

### 2.6 Domain Events

**Responsibilities:** publish in-process domain events after commit for claim submitted, information requested/responded, assigned, reviewed, approved, rejected, and settled actions.

**Proposed:** an outbox table provides durable publication when Kafka is enabled. Kafka is not implemented at baseline.

## 3. Package Structure

```text
com.insurance.claims
├── api/controller
├── claim
│   ├── entity
│   ├── repository
│   ├── service
│   └── dto
├── workflow
│   ├── entity
│   ├── service
│   └── repository
├── assignment
│   ├── entity
│   ├── service
│   └── repository
├── reporting
│   ├── service
│   ├── repository
│   └── dto
├── security
├── event
└── config
```

Module dependencies are directional: controllers call application services; services call repositories/domain rules; reporting only reads domain projections; all modules use shared security and infrastructure configuration.

## 4. Domain Design

### 4.1 Core Entities and Relationships

```mermaid
erDiagram
    CLAIM ||--o{ CLAIM_STATUS_HISTORY : has
    CLAIM ||--o{ CLAIM_INFORMATION_REQUEST : has
    CLAIM ||--o{ CLAIM_ASSIGNMENT : has
    CLAIM ||--o{ CLAIM_REVIEW : has
    CLAIM ||--o{ CLAIM_SETTLEMENT : may_have
    CLAIM }o--|| CLAIMANT : owned_by
    CLAIM_ASSIGNMENT }o--|| CLAIMS_OFFICER : assigned_to
    CLAIM_REVIEW }o--|| CLAIMS_OFFICER : reviewed_by

    CLAIM {
        bigint id PK
        varchar reference UK
        varchar claimant_id FK
        varchar market
        varchar claim_type
        varchar status
        bigint version
        timestamp submitted_at
    }
    CLAIM_STATUS_HISTORY {
        bigint id PK
        bigint claim_id FK
        varchar from_status
        varchar to_status
        varchar actor_id
        varchar reason
        timestamp occurred_at
    }
    CLAIM_ASSIGNMENT {
        bigint id PK
        bigint claim_id FK
        varchar officer_id FK
        varchar team_id
        timestamp assigned_at
    }
```

### 4.2 Aggregates

- **Claim aggregate:** `Claim` is the aggregate root. Status, status history, information requests, assignments, reviews, and settlement state are changed through aggregate/application rules.
- **OfficerAssignment aggregate:** proposed separate aggregate or value object for assignment history and current assignment. It must not allow an assigned claim to be reassigned concurrently.
- **Settlement aggregate:** settlement details are attached to an approved claim and become immutable after completion.

### 4.3 Business Invariants

- Incident date is not in the future.
- Claim type is `MOTOR` or `PROPERTY` and market is one of the six supported APAC markets.
- Every claim begins as `SUBMITTED`.
- Status history has exactly one entry for each successful status change.
- Only an authorized claimant may submit or respond for their own claim.
- An officer may review only a claim assigned to that officer unless manager policy grants a team override.
- Approval requires an allowed state and approved amount according to market policy.
- Rejection requires a reason.
- Settlement requires approval and may not exceed approved liability unless an explicit override is authorized.
- Optimistic locking rejects stale writes with HTTP 409.

### 4.4 Lifecycle

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED
    SUBMITTED --> UNDER_REVIEW
    SUBMITTED --> ADDITIONAL_INFORMATION_REQUIRED
    ADDITIONAL_INFORMATION_REQUIRED --> UNDER_REVIEW
    UNDER_REVIEW --> APPROVED
    UNDER_REVIEW --> REJECTED
    APPROVED --> SETTLED
    REJECTED --> [*]
    SETTLED --> [*]

    SUBMITTED --> REJECTED
    UNDER_REVIEW --> ADDITIONAL_INFORMATION_REQUIRED
```

Assignment is an independent metadata operation and does not replace the claim lifecycle state. Every transition requires an actor and reason where applicable.

### 4.5 Transaction Boundaries

- Claim submission: create `Claim` and initial status-history entry in one transaction.
- Information request/respond: update request state and optional status in one transaction.
- Assignment: update current assignment, assignment history, and claim version atomically.
- Review/approve/reject: validate state and actor, update claim, add history, and emit in-process/outbox event atomically.
- Settlement: validate approval/amount, create settlement, update status, history, liability data, and event atomically.
- Reporting reads are transaction-read-only and execute repository aggregation queries.

## 5. API Design

All HTTP APIs use `/api/v1`, JSON, OpenAPI, pagination by `page` and `size`, sorting by `sort`, and stable error contracts.

| Method | Endpoint | DTO | Required role | Purpose |
|---|---|---|---|---|
| POST | `/api/v1/claims` | `SubmitClaimRequest` | CLAIMANT | Submit claim |
| GET | `/api/v1/claims/{claimId}` | — | CLAIMANT/CLAIMS_OFFICER/MANAGER subject to scope | Retrieve details |
| GET | `/api/v1/claims/{claimId}/status` | — | CLAIMANT/CLAIMS_OFFICER/MANAGER subject to scope | Track status and history |
| GET | `/api/v1/claimants/me/claims` | query filters | CLAIMANT | Claimant history |
| POST | `/api/v1/claims/{claimId}/information-requests` | `RequestInformationRequest` | CLAIMS_OFFICER | Request information |
| POST | `/api/v1/claims/{claimId}/additional-information` | `SubmitAdditionalInformationRequest` | CLAIMANT owner | Submit response |
| GET | `/api/v1/officer/claims/incoming` | query filters | CLAIMS_OFFICER | Incoming queue |
| POST | `/api/v1/claims/{claimId}/assignments` | `AssignOfficerRequest` | CLAIMS_OFFICER/MANAGER | Assign officer |
| GET | `/api/v1/officers/me/claims` | query filters | CLAIMS_OFFICER | Assigned workload |
| POST | `/api/v1/claims/{claimId}/review` | `ReviewClaimRequest` | CLAIMS_OFFICER | Record review |
| POST | `/api/v1/claims/{claimId}/approval` | `ApproveClaimRequest` | CLAIMS_OFFICER/MANAGER per policy | Approve |
| POST | `/api/v1/claims/{claimId}/rejection` | `RejectClaimRequest` | CLAIMS_OFFICER/MANAGER per policy | Reject |
| POST | `/api/v1/claims/{claimId}/settlement` | `SettleClaimRequest` | CLAIMS_OFFICER/MANAGER per policy | Settle |
| GET | `/api/v1/managers/claims/metrics/total` | query filters | MANAGER | Total claims |
| GET | `/api/v1/managers/claims/outstanding` | query filters | MANAGER | Outstanding claims |
| GET | `/api/v1/managers/claims/metrics/by-status` | query filters | MANAGER | Status grouping |
| GET | `/api/v1/managers/claims/metrics/by-officer` | query filters | MANAGER | Officer grouping |
| GET | `/api/v1/managers/claims/metrics/outstanding-liability` | query filters | MANAGER | Liability exposure |
| GET | `/api/v1/managers/teams/{teamId}/workload` | query filters | MANAGER | Team workload |
| GET | `/api/v1/managers/teams/{teamId}/performance` | query filters | MANAGER | Team performance |

### 5.1 Request and Response DTO Principles

Requests contain only fields the caller may control. Responses use immutable records and never expose JPA entities. Common response data includes claim reference, status, market, claim type, submitted time, and authorized actor details.

### 5.2 Filtering and Pagination

Recommended filters: `market`, `claimType`, `status`, `officerId`, `teamId`, `fromDate`, `toDate`, and `outstandingOnly`. Pagination defaults to 20 records and caps page size at 100.

### 5.3 Error Contract

```json
{
  "timestamp": "2026-12-11T10:15:30+05:30",
  "status": 409,
  "error": "CONFLICT",
  "code": "CLAIM_STATE_CONFLICT",
  "message": "The claim state changed; refresh and retry.",
  "path": "/api/v1/claims/CLM-123/approval",
  "fieldErrors": []
}
```

HTTP semantics:

- `400` validation or malformed input
- `401` unauthenticated
- `403` authenticated but unauthorized
- `404` not found or inaccessible record according to privacy policy
- `409` lifecycle conflict or stale optimistic-lock version
- `422` domain rule rejected if used instead of 409 consistently
- `500` unexpected server error without sensitive details

## 6. Data Design

### 6.1 Tables

- `claims`
- `claim_status_history`
- `claim_information_request`
- `claim_assignment`
- `claim_review`
- `claim_settlement`
- `officer_team_assignment`
- `domain_event_outbox` (proposed)
- `databasechangelog` / `databasechangeloglock` (Liquibase)

### 6.2 Keys and Constraints

- Claims use surrogate `BIGINT` primary key and unique reference.
- Status history and assignments use surrogate primary keys plus indexed foreign keys.
- Required status, market, claim type, claimant, timestamps, and version are non-null.
- Unique constraints: claim reference, active assignment per claim, and one outbox event ID per delivery where applicable.
- `claims.version` uses JPA optimistic locking.

### 6.3 Indexes

- `claims(status, market, submitted_at)` for queues and reporting.
- `claims(claimant_id, submitted_at)` for claimant history.
- `claim_assignment(claim_id, officer_id, assigned_at)` for workload and assignment queries.
- `claim_status_history(claim_id, occurred_at)` for status history.
- `claim_settlement(claim_id)` for settlement lookup.
- `domain_event_outbox(status, available_at)` for future Kafka relay.

### 6.4 Financial Precision

Use `NUMERIC(19,4)` or a market-approved equivalent for monetary values. Currency is stored separately per claim/settlement. Avoid floating-point calculations and Java `double`. Proposed liability formula: unresolved claim approved/reserve amount plus approved-but-not-paid amount, minus settled amount, grouped by currency. The exact accounting formula remains a business decision.

## 7. Communication Design

### 7.1 REST vs Kafka

REST is required for request/response operations. Kafka is optional for future cross-context notification and decoupled integrations. It must not replace database-authoritative workflow operations.

### 7.2 Synchronous Operations

Submission, retrieval, assignment, review, approval, rejection, and settlement remain synchronous database transactions. Reporting reads use synchronous repository queries.

### 7.3 Asynchronous Events

A domain event is published after commit. Initial proposed events:

- `ClaimSubmitted`
- `AdditionalInformationRequested`
- `AdditionalInformationSubmitted`
- `ClaimAssigned`
- `ClaimReviewed`
- `ClaimApproved`
- `ClaimRejected`
- `ClaimSettled`

### 7.4 Delivery Guarantees

At-least-once delivery is the proposed Kafka strategy. Consumers must deduplicate using event ID and version. Event payload is versioned and idempotency-keyed. Outbox records are inserted in the business transaction and a relay publishes them later.

```mermaid
sequenceDiagram
    participant API
    participant Service
    participant DB
    participant Outbox
    participant Relay
    participant Kafka

    API->>Service: mutate claim
    Service->>DB: transaction
    DB->>Outbox: insert event
    DB-->>Service: commit
    Relay->>Outbox: read unpublished
    Relay->>Kafka: publish event
    Relay->>Outbox: mark published
```

## 8. Security Design

### 8.1 Authentication

The assessment baseline requires authentication but does not mandate an identity provider. Local development may use in-memory test users; production is proposed to use JWT validation against an OIDC issuer.

### 8.2 Authorization

- Claimants may submit and access only their own claims.
- Claims officers may view/act on assigned claims and incoming claims permitted for their market/team.
- Managers may view aggregates and team scopes and may assign claims according to policy.
- Authorization combines role checks with ownership/team/market scoping.

### 8.3 Security Limitations

- In-memory users are not production authentication.
- CSRF configuration and password storage must be hardened for browser deployments.
- H2 console must remain disabled outside local development.
- Swagger UI is allowed locally but should be controlled in production.
- Sensitive claim documents and claimant identity fields require data minimization and audit controls not defined in the local scaffold.

## 9. Request Processing

```mermaid
sequenceDiagram
    participant Client
    participant Controller
    participant Security
    participant Service
    participant Repository
    participant H2

    Client->>Controller: HTTP request /api/v1
    Controller->>Security: authenticate and authorize
    Security-->>Controller: principal and roles
    Controller->>Controller: validate DTO
    Controller->>Service: application command
    Service->>Service: lifecycle/domain invariant
    Service->>Repository: save/load aggregate
    Repository->>H2: JDBC transaction
    H2-->>Repository: result
    Repository-->>Service: entity
    Service-->>Controller: response DTO
    Controller-->>Client: HTTP result
```

## 10. Risks and Trade-offs

- H2 is suitable for assessment/local testing but not as a production claims database.
- URI versioning is simple but can require parallel controller contracts in future releases.
- Kafka adds operational complexity and is deferred until external consumption is required.
- Optimistic locking improves concurrency correctness but requires 409 handling and client retry guidance.
- Strong lifecycle automation improves consistency but state names and policy approval rules remain unresolved.
- Cross-market reporting requires explicit currency and team scoping decisions.
- In-process Spring events do not survive process restart; outbox/Kafka is necessary for durable integration.

## 11. Evaluation Mapping

- **Planning and Architecture:** modular-monolith boundaries, ADRs, package layout, lifecycle and communication design.
- **Service and API Design:** versioned endpoints, DTOs, pagination, filtering, and error contract.
- **Clean Architecture:** aggregate boundaries, application services, repositories, central transitions, and domain events.
- **Test Automation:** unit/integration test targets for transitions, concurrency, security, and aggregation.
- **Security and Code Quality:** RBAC, ownership, market/team scope, centralized errors, logging and H2 isolation.
- **Data and Integration:** Liquibase, JPA, indexes, money precision, outbox and optional Kafka.
- **Functional Completeness:** claimant, officer, workflow and manager requirements mapped by FR IDs.
- **AI Collaboration:** AI working journal records decisions and actual validation results.

## 12. Open Decisions

1. Confirm exact six APAC market codes and team mappings.
2. Confirm the canonical claim lifecycle and whether rejected or settled claims may reopen.
3. Choose one liability formula and currency aggregation policy.
4. Confirm reassignment, approval, and override permissions.
5. Choose local versus OIDC authentication for demonstration and final assessment.
6. Decide whether Kafka/outbox will be implemented or remain ADR-only.