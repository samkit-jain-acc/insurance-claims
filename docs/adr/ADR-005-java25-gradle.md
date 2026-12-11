# ADR-005: Java 25 and Gradle Groovy DSL

- Status: Accepted
- Date: 2026-12-11

## Context

The project explicitly requires Java 25 and Gradle rather than Maven. The build must execute through a maintained wrapper and avoid preview features.

## Decision

Use Java 25, Gradle 9.1.0 or newer, Groovy DSL, Java toolchain language version 25, compiler release 25, the Spring Boot Gradle plugin, dependency management, and JaCoCo.

## Alternatives

- Java 21 or Java 17: rejected because it violates the mandatory platform requirement.
- Maven: rejected because Gradle is exclusive.
- Kotlin DSL: rejected because Groovy DSL is specified.

## Consequences

- Builds are reproducible through `gradlew.bat` or `./gradlew`.
- Spring Boot and dependency versions must remain compatible with Java 25 and Gradle 9.
- IDE and CI runtimes must use JDK 25; no preview features are enabled.

## Evaluation Mapping

Planning and Architecture, Test Automation, and Code Quality.
