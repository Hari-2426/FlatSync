# FlatSync

> **Don't just find a room. Find people you can comfortably live with.**

[![Java](https://img.shields.io/badge/Java-21-007396?style=flat-square&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18.3-61DAFB?style=flat-square&logo=react&logoColor=black)](https://react.dev/)
[![Vite](https://img.shields.io/badge/Vite-6.0-646CFF?style=flat-square&logo=vite&logoColor=white)](https://vitejs.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://neon.tech/)
[![Flyway](https://img.shields.io/badge/Flyway-V1--V17-CC0200?style=flat-square)](https://flywaydb.org/)
[![WebSocket](https://img.shields.io/badge/WebSocket-STOMP%201.2-262B31?style=flat-square)](https://stomp.github.io/)

FlatSync is a compatibility-driven flatmate discovery and shared household management platform that helps users find suitable accommodation, connect with compatible flatmates, and manage everyday shared living responsibilities.

---

## Table of Contents

1. [Problem Statement](#problem-statement)
2. [Solution](#solution)
3. [Key Features](#key-features)
4. [Technology Stack](#technology-stack)
5. [System Architecture](#system-architecture)
6. [Project Structure](#project-structure)
7. [Database Architecture](#database-architecture)
8. [Core Algorithms](#core-algorithms)
9. [Authentication & Security](#authentication--security)
10. [Real-Time Communication](#real-time-communication)
11. [Local Setup & Environment Variables](#local-setup--environment-variables)
12. [API Documentation](#api-documentation)
13. [Testing](#testing)
14. [Future Enhancements](#future-enhancements)

---

## Problem Statement

Shared living searches typically fragment across unmoderated listing boards, ad-hoc messaging groups, spreadsheets, and separate expense apps:
- Property portals optimize for square footage and rent, not lifestyle compatibility between future flatmates.
- Group households struggle to assess whether a new applicant fits everyone, often hiding friction with the least-compatible member.
- Once moved in, flatmates rely on informal reminders for rent splits, chores, swaps, and settlements, leading to drift, disputes, and lost audit history.

## Solution

FlatSync unifies the full shared-living lifecycle inside one modular full-stack platform:
- **Discovery before move-in**: Location-aware property discovery and weighted compatibility matching across individual pairs and existing households.
- **Real-time coordination**: Native WebSocket/STOMP messaging, delivery/read receipts, typing indicators, and persistent in-app notifications.
- **Day-to-day household operations**: Immutable double-entry shared expense ledger with integer paise splitting, deterministic debt simplification, receiver-confirmed settlements, and Round Robin recurring task rotation.
- **Isolated platform administration**: A completely separate React administration application with isolated JWT audiences, mandatory OTP login, moderation workflows, analytics, announcements, and append-only audit logging.

---

## Key Features

### User Platform (`flatsync-frontend` on `:5173`)

| # | Feature | Implemented Capabilities |
| --- | --- | --- |
| 1 | **Landing Page** | Responsive editorial layout, timed 7-slide hero slideshow, navigation dropdown, features showcase, how-it-works section, and accessible FAQ accordion. |
| 2 | **Authentication & Authorization** | Sign up, email OTP verification, login, forgot/reset password, authenticated password change, in-memory 15-min JWT access tokens, HttpOnly server-managed session restoration, and rotating refresh tokens with reuse detection. |
| 3 | **Profile & Onboarding** | Multi-step dynamic onboarding driven by selected purposes, 5-tab categorized profile management, lifestyle & discovery preferences, residential address, and preview-before-upload avatars. |
| 4 | **Settings & Privacy** | Account security controls, opt-in flatmate discovery visibility (`VISIBLE` / `HIDDEN`), notification category toggles, and blocked users management. |
| 5 | **Property Listing** | 5-step listing wizard with debounced server auto-save, optimistic locking (`@Version`), property photo upload/reordering/cover selection, pricing & amenities, safe preview, and draft/publish revision workflow. |
| 6 | **Property Discovery** | Database-level filtered search, 118 seeded Indian cities with alias resolution (e.g., `bangalore` → `Bengaluru`), centralized location selector, saved shortlist, recently viewed tracking, and deterministic recommendations. |
| 7 | **Flatmate Discovery** | 100-point weighted compatibility matching, per-field lifestyle sharing controls, connection requests with concurrency-safe pair locks, saved flatmates, bidirectional blocking, and confidential reporting. |
| 8 | **Real-Time Messaging** | One-to-one flatmate and property enquiry conversations over native WebSocket STOMP 1.2, cursor-paginated history, monotonic sent/delivered/read receipts, presence, typing indicators, and idempotent retries. |
| 9 | **Notifications** | Persistent categorized notifications, unread badge counts, snapshot mark-all-read, soft delete, multi-tab sync, notification preferences, and post-commit STOMP delivery. |
| 10 | **Household Management** | Standalone households independent of listings, optional listing link, SHA-256 hashed 48h invitations, join requests (`PESSIMISTIC_WRITE`), consent-based admin transfer, house rules, and privacy-safe group compatibility breakdown. |
| 11 | **Shared Expenses & Settlements** | Equal, exact, and largest-remainder percentage splits in integer paise, immutable zero-sum ledger, audited reversals, greedy debt simplification, partial/full external settlements with receiver confirmation, and Recharts spending insights. |
| 12 | **Household Tasks & Chores** | One-off and recurring tasks, automatic Round Robin rotation, month-end date clamping, mutual task swaps, overdue tracking, weekly/monthly calendar, in-app reminders, and contribution analytics. |
| 13 | **Personalised Dashboard** | Full-width 4-section vertical overview: Personalised Daily Summary, Needs Your Attention, Financial Overview (Recharts `AreaChart`), and Weekly Planner — powered by a single aggregation module and existing WebSocket queues. |

### Administration Portal (`flatsync-admin` on `:5174`)

| # | Feature | Implemented Capabilities |
| --- | --- | --- |
| 14 | **Administration Portal** | Completely separate React frontend with zero admin links in the user app, one-time env-gated `SUPER_ADMIN` bootstrap, `SUPER_ADMIN`/`ADMIN`/`USER` RBAC, isolated `flatsync-admin` JWT audience & cookies, mandatory login OTP, 24h hashed admin invitations, user & property moderation, privacy-safe household views, report cases, targeted announcements, platform analytics, platform settings, and append-only redacted audit logs. |

---

## Technology Stack

### Backend (`flatsync-backend`)
- **Language & Framework**: Java 21, Spring Boot 3.4.5
- **Web & Real-Time**: Spring Web, Spring WebSocket (STOMP 1.2), Spring Validation, Spring Scheduler
- **Security**: Spring Security, OAuth2 Resource Server JWT, Spring Security JOSE, BCrypt
- **Persistence**: Spring Data JPA, Hibernate, PostgreSQL (Neon), Flyway (`V1`–`V17`)
- **Mapping & Boilerplate**: MapStruct 1.6.3, Lombok
- **Email & Docs**: Spring Boot Mail (`JavaMailSender`), Thymeleaf HTML templates, Springdoc OpenAPI 2.8.5 (Swagger UI)
- **Testing**: Spring Boot Test, Spring Security Test, Testcontainers PostgreSQL

### Frontends (`flatsync-frontend` & `flatsync-admin`)
- **Core**: React 18.3, Vite 6.0, React Router 7
- **UI & Visualization**: Pure CSS custom properties, `@fontsource-variable/manrope`, Lucide React, Framer Motion, Recharts 3
- **Real-Time (user app)**: `@stomp/stompjs` 7.5 over native WebSocket

---

## System Architecture

FlatSync uses a **feature-based modular monolith** backend with strict separation of `controller/`, `requestdtos/`, `responsedtos/`, `entity/`, `repository/`, `service/`, `serviceimpl/`, `mapper/`, `validator/`, `calculator/`, `enums/`, `exception/`, and `constants/`.

See [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md) for full Mermaid architecture, authentication lifecycle, household membership, expense settlement, and real-time notification diagrams.

---

## Project Structure

```text
FlatSync/
├── flatsync-frontend/            # Normal user React + Vite app (:5173)
├── flatsync-admin/               # Isolated administration React + Vite app (:5174)
├── flatsync-backend/             # Shared Spring Boot 3.4.5 modular monolith (:8080)
│   └── src/main/resources/
│       └── db/migration/         # Flyway SQL migrations (V1–V17)
├── docs/                         # Architecture, algorithms, DB schema, API & setup docs
│   ├── ARCHITECTURE.md
│   ├── ALGORITHMS.md
│   ├── DATABASE_SCHEMA.md
│   ├── API_DOCUMENTATION.md
│   ├── WEBSOCKET_DOCUMENTATION.md
│   ├── ADMIN_SETUP.md
│   ├── ADMIN_SECURITY.md
│   └── LOCAL_SETUP.md
├── postman/                      # Sanitized Postman collections & environment template
├── .env.example                  # Exact environment variable template
├── .gitignore                    # Comprehensive Java, Node, secret & upload ignores
└── README.md
```

---

## Database Architecture

- **17 Flyway migrations** (`V1` through `V17`) targeting PostgreSQL (Neon).
- UUID primary keys and UTC `TIMESTAMPTZ` timestamps across all tables.
- Partial unique indexes enforce single `SUPER_ADMIN`, single active household per user, single active admin per household, canonical connection pairs, and single pending join requests.
- Domain-split Mermaid ER diagrams and full migration index: [docs/DATABASE_SCHEMA.md](./docs/DATABASE_SCHEMA.md).

---

## Core Algorithms

Detailed mathematical formulas, edge cases, complexity analysis, and privacy rules verified directly against the Java implementations are documented in [docs/ALGORITHMS.md](./docs/ALGORITHMS.md):

1. **Individual Compatibility Matching** — 9 factors totaling 100 points (`Location 25`, `Budget 20`, `Food 10`, `Cleanliness 10`, `Sleep 10`, `Move-in 10`, `Smoking 5`, `Drinking 5`, `Pets 5`); unknown factors excluded from denominator; requires ≥ 3 known factors.
2. **Group Compatibility Matching** — `0.70 × Average + 0.30 × Minimum` across 7 household lifestyle factors (`Cleanliness 20%`, `Food 15%`, `Smoking 15%`, `Sleep 15%`, `Guests 15%`, `Drinking 10%`, `Pets 10%`) to surface friction with the least-compatible member without exposing individual scores.
3. **Debt Simplification** — Greedy two-priority-queue algorithm in integer paise with deterministic UUID tie-breaking (`O(n log n)` time, `O(n)` space, ≤ `n − 1` transfers).
4. **Expense Splitting** — Equal, exact, and largest-remainder percentage allocation in exact integer paise preserving zero-sum double-entry ledger invariants.
5. **Task Rotation** — `Math.floorMod`-safe Round Robin rotation with timezone-aware recurrence, month-end day clamping, and duplicate occurrence prevention.

---

## Authentication & Security

- **Zero browser token persistence**: Access tokens stay strictly in React memory (never `localStorage` or `sessionStorage`).
- **Two-cookie session model**: Idempotent session restoration (`POST /api/v1/auth/session` via HttpOnly `flatsync_session`) is separated from strict single-use refresh token rotation with reuse detection (`POST /api/v1/auth/refresh` via HttpOnly `flatsync_refresh_token`), preventing race-condition logouts during rapid reloads.
- **Complete Admin Isolation**: Separate `flatsync-admin` JWT audience, separate HttpOnly cookies, mandatory email OTP step, `AdminLiveSessionFilter` live database validation on every request, no public admin registration endpoints, and redacted append-only audit logs. See [docs/ADMIN_SECURITY.md](./docs/ADMIN_SECURITY.md).
- **Hashed Secrets Only**: OTPs (HMAC-SHA256), refresh/session/reset tokens, and invitation codes/links (SHA-256) are never stored in plaintext.

---

## Real-Time Communication

Native WebSocket STOMP 1.2 endpoint at `ws://localhost:8080/ws` authenticated via the `Authorization: Bearer <accessToken>` STOMP `CONNECT` header. All broadcasts are published strictly inside `TransactionSynchronization.afterCommit()` to private `/user/queue/*` destinations. See [docs/WEBSOCKET_DOCUMENTATION.md](./docs/WEBSOCKET_DOCUMENTATION.md).

---

## Local Setup & Environment Variables

Full step-by-step instructions are in [docs/LOCAL_SETUP.md](./docs/LOCAL_SETUP.md) and [docs/ADMIN_SETUP.md](./docs/ADMIN_SETUP.md).

Configuration templates:
- Root reference: [`.env.example`](./.env.example)
- Backend local config: [`flatsync-backend/src/main/resources/application-local.properties.example`](./flatsync-backend/src/main/resources/application-local.properties.example)
- User frontend: [`flatsync-frontend/.env.example`](./flatsync-frontend/.env.example)
- Admin portal: [`flatsync-admin/.env.example`](./flatsync-admin/.env.example)

Quick start:

```powershell
# 1. Backend (:8080)
cd flatsync-backend
mvn clean package
java -jar target\flatsync-backend-1.0.0.jar --spring.profiles.active=dev,local

# 2. User Frontend (:5173)
cd flatsync-frontend
npm ci
npm run dev -- --port 5173 --strictPort

# 3. Admin Portal (:5174)
cd flatsync-admin
npm ci
npm run dev -- --port 5174 --strictPort
```

---

## API Documentation

- **Swagger UI** (dev profile): `http://localhost:8080/swagger-ui/index.html`
- **REST Reference**: [docs/API_DOCUMENTATION.md](./docs/API_DOCUMENTATION.md)
- **WebSocket Reference**: [docs/WEBSOCKET_DOCUMENTATION.md](./docs/WEBSOCKET_DOCUMENTATION.md)
- **Postman Collections**: 11 sanitized collections plus an environment template under [`postman/`](./postman/)

---

## Testing

```powershell
cd flatsync-backend
mvn clean test
```

> `AuthPostgresIntegrationTest` uses Testcontainers PostgreSQL and is automatically skipped (`disabledWithoutDocker = true`) when Docker is unavailable.

---

## Future Enhancements

Planned roadmap items (not yet implemented):
- Scheduled email notifications using CRON jobs
- AI-powered compatibility explanations
- Natural language property search
- AI-assisted expense entry
- Ask FlatSync household assistant
- Cloudinary image storage
- Production deployment
