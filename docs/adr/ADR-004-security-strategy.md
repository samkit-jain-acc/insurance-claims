# ADR-004: Spring Security with Role and Scope Authorization

- Status: Accepted with local assessment limitation
- Date: 2026-12-11

## Status Context

An identity provider is not specified. The system has CLAIMANT, CLAIMS_OFFICER, and MANAGER roles and ownership/team/market scoping requirements.

## Decision

Use Spring Security for authentication and authorization. The local assessment may use test users. Future production authentication should validate JWTs from an OIDC provider. Authorization combines role checks with claim ownership and officer market/team scope.

## Alternatives

- Identity provider integration now: deferred because issuer, claims, and provisioning are unspecified.
- Role-only authorization: rejected because it permits cross-claimant and cross-market access.

## Consequences

- In-memory users must never be treated as production credentials.
- Central security policy reduces inconsistent controller checks.
- Managers require authorized team/market scope before aggregate or workload access.
- Health, H2, and Swagger exposure must remain environment-controlled.

## Evaluation Mapping

Security and Code Quality, Service/API Design, and Functional Completeness.
