# FlatSync Backend

Modular monolith backend for **FlatSync** built with **Java 21**, **Spring Boot 3.4.5**, **PostgreSQL (Neon)**, **Flyway (`V1`–`V17`)**, **Spring Security + OAuth2 Resource Server JWT**, **WebSocket STOMP 1.2**, **BCrypt**, **MapStruct**, **Lombok**, **Thymeleaf**, **JavaMailSender**, **Spring Scheduler**, and **Springdoc OpenAPI**.

## Documentation & Postman Collections

- [Local Setup Guide](../docs/LOCAL_SETUP.md)
- [System Architecture](../docs/ARCHITECTURE.md)
- [Core Algorithms](../docs/ALGORITHMS.md)
- [Database Schema (`V1`–`V17`)](../docs/DATABASE_SCHEMA.md)
- [REST API Documentation](../docs/API_DOCUMENTATION.md)
- [WebSocket STOMP Documentation](../docs/WEBSOCKET_DOCUMENTATION.md)
- [Admin Portal Setup](../docs/ADMIN_SETUP.md)
- [Admin Security & Permissions](../docs/ADMIN_SECURITY.md)
- [Postman Collections](../postman/)

## Quick Start

1. Copy `src/main/resources/application-local.properties.example` to `src/main/resources/application-local.properties` and populate your local database, SMTP, and cryptographic secrets (never commit `application-local.properties`).
2. Build and run:

```powershell
mvn clean package
java -jar target\flatsync-backend-1.0.0.jar --spring.profiles.active=dev,local
```

3. Swagger UI (development profile): `http://localhost:8080/swagger-ui/index.html`

## Running Tests

```powershell
mvn clean test
```

> `AuthPostgresIntegrationTest` uses **Testcontainers PostgreSQL** and is automatically skipped (`disabledWithoutDocker = true`) when Docker is not running.
