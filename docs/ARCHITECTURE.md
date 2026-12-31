# FlatSync — System Architecture

FlatSync is designed as a **feature-based modular monolith** backend serving two strictly isolated React + Vite single-page applications backed by a single PostgreSQL database.

## High-Level System Architecture

```mermaid
flowchart TB
    subgraph Clients["Frontend Applications"]
        WEB["flatsync-frontend<br/>React 18 + Vite 6 (:5173)<br/>Normal User App"]
        ADMIN["flatsync-admin<br/>React 18 + Vite 6 (:5174)<br/>Isolated Admin Portal"]
    end

    subgraph Backend["flatsync-backend — Spring Boot 3.4.5 (Java 21, :8080)"]
        SEC["Spring Security Filter Chain<br/>JWT (aud: flatsync-web | flatsync-admin)<br/>AdminLiveSessionFilter + CORS"]
        WS["STOMP WebSocket Broker<br/>/ws + User Queues"]
        SCHED["Spring Scheduler<br/>Recurring Tasks & Reminders"]

        subgraph Modules["Domain Modules (com.flatsync.*)"]
            M1["authentication · user<br/>profile · onboarding · preference"]
            M2["listing · discovery · location<br/>savedlisting · recentlyviewed"]
            M3["flatmate · connection<br/>savedflatmate · moderation"]
            M4["messaging · notification · activity"]
            M5["household · groupcompatibility"]
            M6["expense · balance · settlement"]
            M7["task · taskrotation · taskswap"]
            M8["dashboard · admin"]
        end

        STORE["Local File Storage<br/>uploads/avatars & uploads/listings"]
    end

    DB[("PostgreSQL (Neon)<br/>Flyway V1–V17")]
    SMTP["SMTP Mail Server<br/>(Thymeleaf HTML Templates)"]

    WEB -- "REST (Bearer JWT + HttpOnly Cookies)" --> SEC
    WEB -- "Native WebSocket (STOMP 1.2)" --> WS
    ADMIN -- "REST (aud=flatsync-admin + HttpOnly Admin Cookies)" --> SEC
    SEC --> Modules
    WS --> Modules
    SCHED --> M7
    Modules --> DB
    Modules --> STORE
    Modules --> SMTP
```

## Strict Modular Monolith Layering

Every domain module under `com.flatsync.<feature>` separates concerns into dedicated packages:

```text
com.flatsync.<feature>/
├── controller/       # REST endpoints (never expose JPA entities)
├── requestdtos/      # Validated inbound DTOs (@Valid)
├── responsedtos/     # Outbound API DTOs wrapped in ApiResponseDTO<T>
├── entity/           # JPA entities with UUID PKs & UTC TIMESTAMPTZ
├── repository/       # Spring Data JPA repositories & specifications
├── service/          # Service interfaces
├── serviceimpl/      # Business logic & @Transactional boundaries
├── mapper/           # MapStruct / explicit DTO mappers
├── validator/        # Domain-specific validation rules
├── calculator/       # Pure deterministic calculation engines
├── enums/            # Domain enumerations
├── exception/        # Feature-specific exceptions
├── constants/        # Weights, limits & domain constants
└── scheduler/        # Scheduled jobs (where applicable)
```

Global cross-cutting infrastructure lives under `config/`, `security/`, `common/`, `exception/`, and `integration/`.

## Authentication & Session Restoration Lifecycle

FlatSync keeps **JWT access tokens strictly in memory** (never `localStorage` or `sessionStorage`) and separates **idempotent browser reload restoration** from **strict single-use refresh token rotation**:

```mermaid
sequenceDiagram
    participant UI as React Client
    participant API as Spring Boot Backend
    participant DB as PostgreSQL

    UI->>API: POST /api/v1/auth/login (email, password)
    API->>DB: Verify BCrypt hash, create auth_session & refresh_token (SHA-256)
    API-->>UI: 200 OK (in-memory 15m JWT) + HttpOnly cookies (flatsync_session, flatsync_refresh_token)

    Note over UI,API: Rapid browser reload / multi-tab startup
    UI->>API: POST /api/v1/auth/session (HttpOnly flatsync_session)
    API->>DB: Validate active auth_session (does NOT rotate refresh token)
    API-->>UI: 200 OK (fresh 15m JWT)
    UI->>API: GET /api/v1/users/me (Bearer JWT)

    Note over UI,API: Access token expiry during active session
    UI->>API: POST /api/v1/auth/refresh (HttpOnly flatsync_refresh_token)
    API->>DB: Atomic rotation + reuse detection
    API-->>UI: 200 OK (new 15m JWT) + rotated HttpOnly cookie
```

The Administration Portal (`flatsync-admin`) mirrors this architecture with **completely isolated credentials**:
- JWT audience: `flatsync-admin` (normal `flatsync-web` tokens are rejected on `/api/v1/admin/**`, and vice versa).
- Cookies: `flatsync_admin_session` and `flatsync_admin_refresh_token` (`Path=/api/v1/admin/auth`).
- Mandatory email OTP step (`ADMIN_LOGIN_OTP`) before any admin session is issued.
- Per-request `AdminLiveSessionFilter` checks active session, account status, role, and `must_change_password`.

## Household Membership Lifecycle

Households are independent from property listings (users can create a household without listing a flat, or optionally link an eligible published listing). Every membership change requires explicit consent and preserves history.

```mermaid
stateDiagram-v2
    [*] --> InvitedOrRequested: Admin sends invite / User applies
    InvitedOrRequested --> ActiveMember: Admin approves (PESSIMISTIC_WRITE lock)
    InvitedOrRequested --> Closed: Declined / Cancelled / Expired
    ActiveMember --> AdminRole: Consent-based admin transfer accepted
    AdminRole --> ActiveMember: Transfers admin role to another active member
    ActiveMember --> Left: Leaves household (zero unsettled balance check)
    ActiveMember --> Removed: Removed by admin (historical row preserved)
    AdminRole --> Archived: Sole admin archives household
```

Database partial unique indexes enforce:
- At most one `ACTIVE` household per user.
- At most one `ACTIVE` admin per household.
- No duplicate `PENDING` join requests per `(household_id, applicant_id)`.

## Shared Expense & Settlement Workflow

```mermaid
flowchart LR
    C["Create Expense<br/>(Equal / Exact / Percentage)"] --> P{"Creator == Payer?"}
    P -- "Yes" --> POST["POST to Immutable Ledger<br/>(Zero-sum integer paise entries)"]
    P -- "No" --> PEND["PENDING_PAYER_CONFIRMATION"]
    PEND -- "Confirm" --> POST
    PEND -- "Reject" --> REJ["REJECTED (no ledger posting)"]

    POST --> BAL["Compute Net Balances<br/>+ Greedy Debt Simplification"]
    BAL --> SET["Record External Settlement<br/>(PENDING_CONFIRMATION)"]
    SET -- "Receiver confirms" --> CONF["CONFIRMED<br/>(Compensating ledger entry posted)"]
    SET -- "Receiver rejects / Payer cancels" --> STOP["REJECTED / CANCELLED"]
```

## Real-Time Notification & Sync Workflow

```mermaid
sequenceDiagram
    participant SVC as Domain Service (@Transactional)
    participant DB as PostgreSQL
    participant SYNC as TransactionSynchronization.afterCommit()
    participant STOMP as Simple STOMP Broker
    participant UI as Connected Tabs

    SVC->>DB: Persist business change + notification row (dedup key)
    DB-->>SVC: COMMIT
    SVC->>SYNC: Trigger post-commit dispatch
    SYNC->>STOMP: Publish to /user/queue/notification-updates
    SYNC->>STOMP: Publish state sync (/user/queue/task-updates | /user/queue/expense-updates)
    STOMP-->>UI: Push frame to authenticated Principal queues
    UI->>UI: Update badge, toast & debounced active view refresh
```

## Current Storage & Scaling Boundaries

- **File storage**: Avatars and property photographs are stored on the local filesystem under `uploads/avatars` and `uploads/listings`, served via authorized endpoints with `X-Content-Type-Options: nosniff` (no binary blobs stored in PostgreSQL).
- **WebSocket broker**: Spring's in-memory simple broker (`enableSimpleBroker("/queue")`) targets single-instance development. Horizontal multi-node scaling can swap this for an external STOMP broker relay (e.g., RabbitMQ/ActiveMQ) with Redis-backed presence.
