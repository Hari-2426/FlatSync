# FlatSync — Local Setup Guide

## Prerequisites

- **Java 21** (e.g., Eclipse Temurin JDK 21)
- **Apache Maven 3.9+**
- **Node.js 18+** and `npm`
- **PostgreSQL 15+** (local instance or a free [Neon](https://neon.tech) serverless database)
- **SMTP credentials** (optional for browsing UI; required for email OTP verification and password resets — e.g., a Gmail account with a 16-character Google App Password)

## 1. Clone the Repository

```bash
git clone <your-repo-url>
cd FlatSync
```

## 2. Configure Environment & Local Properties

### Backend (`flatsync-backend`)

Copy the sanitized template:

```powershell
Copy-Item flatsync-backend\src\main\resources\application-local.properties.example flatsync-backend\src\main\resources\application-local.properties
```

Generate two independent Base64 signing secrets (at least 32 bytes each):

```bash
openssl rand -base64 48
```

Fill in `application-local.properties` (gitignored — never commit it):
- `spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`
- `spring.mail.username`, `spring.mail.password`, `app.mail.from`
- `app.security.jwt.secret`, `app.otp.hmac-secret`
- `app.cors.allowed-origins` (includes both `http://localhost:5173` and `http://localhost:5174`)

### Normal Frontend (`flatsync-frontend`)

```powershell
Copy-Item flatsync-frontend\.env.example flatsync-frontend\.env
```

Default values point to `http://localhost:8080/api/v1` with `VITE_USE_MOCK_AUTH=false`. Never place backend secrets inside `VITE_*` variables.

### Administration Portal (`flatsync-admin`)

```powershell
Copy-Item flatsync-admin\.env.example flatsync-admin\.env
```

Default `VITE_API_BASE_URL` points to `http://localhost:8080/api/v1`.

## 3. Run the Three Applications

### Backend (`:8080`)

```powershell
cd flatsync-backend
mvn clean package
java -jar target\flatsync-backend-1.0.0.jar --spring.profiles.active=dev,local
```

Flyway automatically validates and applies migrations `V1` through `V17` on startup.
- API base URL: `http://localhost:8080/api/v1`
- Swagger UI (dev profile): `http://localhost:8080/swagger-ui/index.html`

### Normal User Frontend (`:5173`)

```powershell
cd flatsync-frontend
npm ci
npm run dev -- --port 5173 --strictPort
```

### Independent Admin Portal (`:5174`)

```powershell
cd flatsync-admin
npm ci
npm run dev -- --port 5174 --strictPort
```

See [ADMIN_SETUP.md](./ADMIN_SETUP.md) for one-time `SUPER_ADMIN` bootstrap instructions.

## 4. Running Automated Tests

```powershell
cd flatsync-backend
mvn clean test
```

> Integration tests using **Testcontainers PostgreSQL** are automatically skipped (`disabledWithoutDocker = true`) when Docker is not running.
