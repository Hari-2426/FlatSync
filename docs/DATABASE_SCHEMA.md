# FlatSync — Database Schema (PostgreSQL / Neon + Flyway)

All Flyway migrations reside in `flatsync-backend/src/main/resources/db/migration/` (`V1` through `V17`).
All primary keys are **UUID** and all timestamps are stored in **UTC (`TIMESTAMPTZ`)**.

## Flyway Migration History

| Version | File | Summary |
| --- | --- | --- |
| `V1` | `V1__create_authentication_tables.sql` | `users`, `otps`, `refresh_tokens`, `password_reset_tokens` |
| `V2` | `V2__add_server_managed_sessions.sql` | `auth_sessions` for idempotent session restoration |
| `V3` | `V3__create_profile_and_preferences.sql` | `user_profiles`, `user_purposes`, `lifestyle_preferences`, `discovery_preferences`, `preferred_localities` |
| `V4` | `V4__extend_user_profile_address.sql` | Nullable private residential address columns on `user_profiles` |
| `V5` | `V5__create_flat_listing_module.sql` | Normalized revision-backed flat listing schema (10 tables, 33 seeded amenities) |
| `V6` | `V6__listing_five_step_redesign.sql` | `title_auto_generated` & 5-step wizard migration |
| `V7` | `V7__create_saved_listings_and_discovery_indexes.sql` | `saved_listings` + discovery performance indexes |
| `V8` | `V8__create_location_module.sql` | `cities` catalog (118 seeded Indian cities & aliases) + `user_search_locations` |
| `V9` | `V9__create_dashboard_activity_and_recent_views.sql` | `recently_viewed_listings` + `user_activities` |
| `V10` | `V10__create_flatmate_discovery_module.sql` | `flatmate_discovery_profiles`, `saved_flatmates`, `connection_requests`, `user_blocks`, `user_reports` |
| `V11` | `V11__add_flatmate_share_personality.sql` | `share_personality` privacy flag + flatmate discovery indexes |
| `V12` | `V12__create_messaging_module.sql` | `conversations`, `conversation_participants`, `messages` |
| `V13` | `V13__create_notification_module.sql` | `notifications`, `notification_preferences` |
| `V14` | `V14__create_household_module.sql` | `households`, `household_members`, `household_invitations`, `household_join_requests`, `household_rules`, `household_activities`, `household_admin_transfers` |
| `V15` | `V15__create_task_module.sql` | `task_schedules`, `task_rotation_members`, `household_tasks`, `task_assignments`, `task_swap_requests`, `task_activities`, `task_reminders` |
| `V16` | `V16__create_expense_and_settlement_module.sql` | `expenses`, `expense_splits`, `expense_revisions`, `ledger_transactions`, `household_ledger_entries`, `settlements`, `settlement_activities`, `settlement_corrections` |
| `V17` | `V17__create_admin_portal_module.sql` | Isolated admin sessions/tokens/invitations, `moderation_actions`, `moderation_cases`, `announcements`, `announcement_recipients`, `admin_audit_logs`, `platform_settings`, `admin_notifications` |

---

## Domain ER Diagrams

### 1. Identity, Sessions & User Profile (`V1`–`V4`)

```mermaid
erDiagram
    users ||--o{ otps : "verifies"
    users ||--o{ refresh_tokens : "rotates"
    users ||--o{ auth_sessions : "restores"
    users ||--o{ password_reset_tokens : "resets"
    users ||--o| user_profiles : "profile"
    users ||--o{ user_purposes : "selects"
    users ||--o| lifestyle_preferences : "lifestyle"
    users ||--o| discovery_preferences : "discovery"
    discovery_preferences ||--o{ preferred_localities : "targets"

    users {
        uuid id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar role "USER | ADMIN | SUPER_ADMIN"
        varchar account_status
        boolean email_verified
        boolean must_change_password
        timestamptz last_login_at
    }
    auth_sessions {
        uuid id PK
        uuid user_id FK
        varchar session_token_hash UK
        timestamptz expires_at
        timestamptz revoked_at
    }
    user_profiles {
        uuid id PK
        uuid user_id FK
        varchar current_city
        boolean onboarding_completed
        varchar onboarding_step
    }
```

### 2. Listings, Discovery & Location (`V5`–`V9`)

```mermaid
erDiagram
    users ||--o{ flat_listings : "owns"
    flat_listings ||--o{ flat_listing_revisions : "versions"
    flat_listing_revisions ||--o| flat_listing_locations : "located_at"
    flat_listing_revisions ||--o| flat_listing_pricing : "priced_at"
    flat_listing_revisions ||--o| flat_listing_preferences : "policies"
    flat_listing_revisions ||--o{ flat_listing_amenities : "includes"
    amenity_catalog ||--o{ flat_listing_amenities : "catalog"
    flat_listing_revisions ||--o{ flat_listing_revision_images : "shows"
    flat_listing_images ||--o{ flat_listing_revision_images : "metadata"
    users ||--o{ saved_listings : "bookmarks"
    flat_listings ||--o{ saved_listings : "saved"
    users ||--o{ user_search_locations : "recent_cities"
    users ||--o{ recently_viewed_listings : "viewed"

    flat_listings {
        uuid id PK
        uuid owner_id FK
        varchar status "DRAFT|ACTIVE|PAUSED|OCCUPIED|EXPIRED|REMOVED"
        varchar moderation_status "CLEAR|HIDDEN|REMOVED"
        uuid published_revision_id
        uuid draft_revision_id
    }
    cities {
        uuid id PK
        varchar canonical_name
        varchar state_name
        text aliases
        boolean is_popular
    }
```

### 3. Flatmates, Messaging & Notifications (`V10`–`V13`)

```mermaid
erDiagram
    users ||--o| flatmate_discovery_profiles : "opt_in"
    users ||--o{ saved_flatmates : "shortlists"
    users ||--o{ connection_requests : "connects"
    users ||--o{ user_blocks : "blocks"
    users ||--o{ user_reports : "reports"
    conversations ||--o{ conversation_participants : "members"
    conversations ||--o{ messages : "contains"
    users ||--o{ notifications : "receives"
    users ||--o| notification_preferences : "configures"

    flatmate_discovery_profiles {
        uuid id PK
        uuid user_id FK
        varchar intent "HAS_FLAT|NEEDS_ROOM|SEARCH_TOGETHER"
        varchar visibility "HIDDEN|VISIBLE"
    }
    conversations {
        uuid id PK
        varchar conversation_type "FLATMATE|PROPERTY_ENQUIRY"
        uuid user_low_id
        uuid user_high_id
        bigint next_message_sequence
    }
    messages {
        uuid id PK
        uuid conversation_id FK
        uuid sender_id FK
        uuid client_message_id
        bigint message_sequence
    }
```

### 4. Households, Tasks & Shared Expenses (`V14`–`V16`)

```mermaid
erDiagram
    households ||--o{ household_members : "has"
    households ||--o{ household_invitations : "invites"
    households ||--o{ household_join_requests : "receives"
    households ||--o{ household_rules : "enforces"
    households ||--o{ task_schedules : "schedules"
    task_schedules ||--o{ task_rotation_members : "rotates"
    task_schedules ||--o{ household_tasks : "materializes"
    household_tasks ||--o{ task_assignments : "assigned"
    household_tasks ||--o{ task_swap_requests : "swaps"
    households ||--o{ expenses : "tracks"
    expenses ||--o{ expense_splits : "splits"
    expenses ||--o{ expense_revisions : "audits"
    ledger_transactions ||--o{ household_ledger_entries : "double_entry"
    households ||--o{ settlements : "settles"
    settlements ||--o{ settlement_corrections : "corrects"

    households {
        uuid id PK
        varchar name
        uuid linked_listing_id FK
        boolean allow_listing_applications
    }
    ledger_transactions {
        uuid id PK
        varchar idempotency_key UK
        uuid reversal_of FK
    }
```

### 5. Administration Portal & Moderation (`V17`)

```mermaid
erDiagram
    users ||--o{ admin_invitations : "invited"
    users ||--o{ admin_sessions : "authenticates"
    admin_sessions ||--o{ admin_refresh_tokens : "rotates"
    users ||--o{ admin_password_reset_tokens : "resets"
    user_reports ||--o| moderation_cases : "escalates"
    users ||--o{ moderation_actions : "executes"
    announcements ||--o{ announcement_recipients : "delivers"
    users ||--o{ admin_audit_logs : "audited"
    users ||--o{ admin_notifications : "alerted"

    admin_audit_logs {
        uuid id PK
        uuid administrator_id FK
        varchar action_type
        jsonb before_snapshot
        jsonb after_snapshot
        varchar outcome "SUCCESS|FAILURE|DENIED"
    }
    platform_settings {
        uuid id PK
        varchar setting_key UK
        varchar setting_value
        varchar value_type
    }
```

---

## Key Database Integrity & Security Guarantees

- **Single Super Admin**: Partial unique index `uq_users_single_super_admin ON users (role) WHERE role = 'SUPER_ADMIN'`.
- **Single Active Household & Admin**: Partial unique indexes on `household_members` ensure at most one active household per user and one active admin per household.
- **Canonical Connection Pairs**: `user_low_id < user_high_id` + partial unique index `uq_conn_active_pair` prevent duplicate opposite-direction requests under concurrency.
- **Zero-Sum Ledger**: Every transaction in `household_ledger_entries` balances to `0.00` INR; foreign key `ON DELETE RESTRICT` preserves historical financial integrity.
- **Hashed Secrets Only**: OTPs store HMAC-SHA256 hashes; refresh tokens, session cookies, reset tokens, household invite tokens, and admin invite tokens store SHA-256 hashes only.
- **No Binary Blobs in DB**: Uploaded avatars and listing photos store metadata and storage keys only.
- **Idempotency**: Enforced via unique constraints on `messages (sender_id, client_message_id)`, `notifications (recipient_id, deduplication_key)`, `household_tasks (schedule_id, scheduled_occurrence_at)`, `expenses`, `ledger_transactions`, and `settlements`.
