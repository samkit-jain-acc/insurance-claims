# Insurance Claims Management Backend

Gradle-based Spring Boot 4 infrastructure scaffold for an insurance claims management modular monolith.

## Platform

- Java 25
- Gradle 9.9.4 wrapper
- Spring Boot 4.0.0
- H2 in-memory database
- Liquibase
- Spring Security
- Springdoc OpenAPI
- JaCoCo

## Build

```powershell
$env:JAVA_HOME="C:\path\to\jdk-25"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat clean build
```

## Run

```powershell
.\gradlew.bat bootRun
```

- Health: http://localhost:8080/health
- H2: http://localhost:8080/h2-console
- Swagger: http://localhost:8080/swagger-ui.html

No insurance claim domain or workflow business logic is implemented in this scaffold.
