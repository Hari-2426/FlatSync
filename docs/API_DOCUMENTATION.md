# FlatSync — REST API Documentation

- **Base URL**: `http://localhost:8080/api/v1`
- **Interactive Swagger UI (dev profile)**: `http://localhost:8080/swagger-ui/index.html`
- **Postman Collections**: See [`../postman/`](../postman/)

## Standard Response Envelope

**Success**
```json
{
  "success": true,
  "message": "Operation successful",
  "data": {},
  "timestamp": "2026-12-31T10:00:00Z"
}
```

**Error**
```json
{
  "success": false,
  "code": "VALIDATION_FAILED",
  "message": "Validation failed",
  "errors": {
    "email": "Please enter a valid email address."
  },
  "timestamp": "2026-12-31T10:00:00Z"
}
```

---

## 1. Authentication & Sessions (`/api/v1/auth`, `/api/v1/users`)

| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| `POST` | `/auth/signup` | Public | Register `PENDING_VERIFICATION` account (`USER`) & send 6-digit OTP |
| `POST` | `/auth/verify-otp` | Public | Verify email OTP & activate account |
| `POST` | `/auth/resend-otp` | Public | Resend OTP (60s cooldown + per-email/IP rate limits) |
| `POST` | `/auth/login` | Public | Return 15m in-memory JWT + HttpOnly `flatsync_session` & `flatsync_refresh_token` cookies |
| `POST` | `/auth/session` | Cookie | Idempotent session restoration (`flatsync_session`) without rotating refresh token |
| `POST` | `/auth/refresh` | Cookie | Atomic refresh token rotation with reuse detection |
| `POST` | `/auth/forgot-password` | Public | Generic confirmation (prevents account enumeration) |
| `POST` | `/auth/verify-reset-otp` | Public | Validate `PASSWORD_RESET` OTP → single-use `resetToken` (10m) |
| `POST` | `/auth/reset-password` | Public | Update password, revoke all active tokens/sessions, notify by email |
| `POST` | `/auth/change-password` | Bearer | Authenticated password change (revokes all sessions) |
| `POST` | `/auth/logout` | Cookie | Revoke active refresh token & server session, clear HttpOnly cookies |
| `GET` | `/users/me` | Bearer | Authenticated user summary & onboarding state |

---

## 2. Profile, Preferences & Onboarding

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/profile/me` | Full profile, address, purposes, lifestyle & discovery preferences, completion % |
| `PUT` | `/profile/personal-info` | Update name, mobile, DOB, gender, occupation, city, bio |
| `PUT` | `/profile/address` | Update private residential address |
| `GET` / `PUT` | `/profile/purposes` | Fetch or update selected platform purposes |
| `POST` / `DELETE` | `/profile/picture` | Upload/replace (`multipart/form-data`, ≤ 5MB, magic-byte verified) or remove avatar |
| `GET` | `/profile/completion` | Dynamic completion % normalized over applicable sections |
| `GET` | `/files/avatars/{fileKey}` | Authenticated avatar download (`nosniff`, private cache) |
| `GET` / `PUT` | `/preferences/lifestyle` | Fetch or update 9 lifestyle preferences |
| `GET` / `PUT` | `/preferences/discovery` | Fetch or update city, localities, budget range, move-in & room/furnishing prefs |
| `GET` | `/onboarding/status` | Dynamic `activeSteps`, `onboardingCompleted`, `onboardingStep`, `nextRoute` |
| `POST` | `/onboarding/skip` | Explicitly skip optional onboarding step |
| `POST` | `/onboarding/complete` | Validate mandatory fields & finalize onboarding |

---

## 3. Flat Listings (`/api/v1/listings`)

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/listings/drafts` | Create a new independent property listing draft |
| `GET` / `DELETE` | `/listings/{listingId}/draft` | Fetch or discard editable draft revision (owner only) |
| `PUT` | `/listings/{listingId}/property` | Save property details (optimistic `@Version` checked) |
| `PUT` | `/listings/{listingId}/location` | Save location details (private street/PIN kept private) |
| `PUT` | `/listings/{listingId}/pricing` | Save rent, deposit, maintenance & charges |
| `PUT` | `/listings/{listingId}/amenities` | Save deduplicated amenity codes |
| `PUT` | `/listings/{listingId}/preferences` | Save listing-specific flatmate policies & house rules |
| `PATCH` | `/listings/{listingId}/progress` | Save `lastVisitedStep` for draft resumption |
| `GET` | `/listings/{listingId}/completion` | Completion %, validation errors & publish checklist |
| `POST` | `/listings/{listingId}/images` | Upload photo (JPEG/PNG/WebP ≤ 5MB, max 10, EXIF stripped) |
| `GET` / `DELETE` | `/listings/{listingId}/images/{imageId}` | Authorized image download or removal |
| `PUT` | `/listings/{listingId}/images/{imageId}/cover` | Set cover photo atomically |
| `PUT` | `/listings/{listingId}/images/order` | Reorder revision photos |
| `GET` | `/listings/{listingId}/preview` | Public-shaped owner preview |
| `POST` | `/listings/{listingId}/publish` | Validate & publish listing / promote draft revision |
| `POST` | `/listings/{listingId}/revisions` | Create isolated draft revision for an active listing |
| `GET` | `/listings/me` | Paginated owner listings + status counts |
| `GET` / `DELETE` | `/listings/{listingId}` | Authorized details or soft-remove |
| `PATCH` | `/listings/{listingId}/status` | Transition lifecycle status (`ACTIVE`, `PAUSED`, `OCCUPIED`, `EXPIRED`, `REMOVED`) |
| `GET` | `/listings/amenities` | Active seeded amenity catalog (33 items) |

---

## 4. Property Discovery, Saved Flats & Location

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/discovery/flats` | Filtered search with canonical city matching & DB-level recommended ranking |
| `GET` | `/discovery/flats/{listingId}` | Public-safe details for active published listing |
| `GET` | `/discovery/suggestions?query=&limit=8` | City, locality & title autocomplete |
| `GET` | `/discovery/recommended?limit=6` | Personalized recommendations |
| `PUT` / `DELETE` | `/saved-listings/{listingId}` | Idempotently save or unsave listing |
| `GET` | `/saved-listings` · `/count` · `/ids` | Paginated shortlist, count & IDs |
| `GET` | `/locations/search?query=&limit=10` | Centralized city/locality search (118 seeded Indian cities & aliases) |
| `GET` | `/locations/popular` | Curated popular cities |
| `GET` / `PUT` | `/locations/selected` | Get/persist active `CITY` or `ALL_CITIES` selection |
| `GET` / `DELETE` | `/locations/recent` · `/{id}` | Manage recent locations (capped at 5) |
| `POST` | `/locations/reverse-geocode` | Resolve coordinates to canonical `{ city, state }` (not stored/logged) |
| `GET` / `POST` / `DELETE` | `/recently-viewed` · `/{listingId}` | Recently viewed properties (capped at 20) |
| `GET` | `/activities/recent?limit=5` | Recent user business events |

---

## 5. Find a Flatmate, Connections, Blocking & Reporting

| Method | Path | Description |
| --- | --- | --- |
| `GET` / `PUT` | `/flatmates/me` | Discovery profile, intent (`HAS_FLAT`/`NEEDS_ROOM`/`SEARCH_TOGETHER`), privacy flags |
| `GET` | `/flatmates/me/preview` | Public-safe self-preview |
| `PATCH` | `/flatmates/me/visibility` | Toggle `HIDDEN` / `VISIBLE` |
| `GET` | `/flatmates` | Search visible non-blocked profiles with global compatibility sorting |
| `GET` | `/flatmates/{profileId}` | Privacy-safe profile details |
| `GET` | `/flatmates/{profileId}/compatibility` | Weighted 100-point compatibility breakdown |
| `GET` | `/flatmates/{profileId}/avatar` | Visibility- & block-checked avatar stream |
| `GET` / `PUT` / `DELETE` | `/saved-flatmates` · `/ids` · `/{profileId}` | Shortlisted flatmates |
| `POST` | `/connections/requests/{profileId}` | Concurrency-safe connection request |
| `GET` | `/connections/requests/received` · `/sent` · `/count` | Pending requests & counts |
| `PATCH` / `DELETE` | `/connections/requests/{requestId}` (`/accept`, `/decline`) | Receiver accept/decline, sender cancel |
| `GET` / `DELETE` | `/connections` · `/{connectionId}` | Mutual connections |
| `POST` / `GET` / `DELETE` | `/blocks` · `/{profileId}` | Bidirectional blocks |
| `POST` | `/reports` | Confidential moderation report |

---

## 6. Messaging & Notifications

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/conversations?filter=&search=` | List conversations (`ALL`, `UNREAD`, `FLATMATE`, `ENQUIRY`) |
| `GET` | `/conversations/search?query=` · `/unread-count` · `/{id}` | Search, unread counts & details |
| `POST` | `/conversations/flatmate/{profileId}` | Open direct flatmate chat (mutual connection required) |
| `POST` | `/conversations/property/{listingId}` | Open property enquiry chat |
| `GET` / `POST` | `/conversations/{id}/messages` | Cursor-paginated history & idempotent REST send |
| `PATCH` | `/conversations/{id}/delivered` · `/read` | Monotonic delivery/read sequence markers |
| `PATCH` | `/conversations/{id}/accept` · `/decline` | Listing owner enquiry decisions |
| `GET` | `/notifications?category=&unreadOnly=&cursor=&limit=` | Cursor-paginated notifications |
| `GET` | `/notifications/unread-count` | Unread counts by category |
| `PATCH` | `/notifications/{id}/read` · `/read-all` | Mark individual or snapshot-all read |
| `DELETE` | `/notifications/{id}` · `/read` | Soft-delete notification(s) |
| `GET` / `PUT` | `/notifications/preferences` | Category toggles & sound preference |

---

## 7. Households & Group Compatibility

| Method | Path | Description |
| --- | --- | --- |
| `GET` / `POST` | `/households/me` · `/households` | Active household / create household |
| `GET` / `PATCH` | `/households/{id}` | View or update household (admin only for update) |
| `POST` | `/households/{id}/archive` | Archive single-member household |
| `GET` | `/households/by-listing/{listingId}` | Privacy-safe linked household summary |
| `GET` / `DELETE` | `/households/{id}/members` · `/{userId}` | List active members / remove member |
| `POST` | `/households/{id}/leave` | Leave household (checks admin transfer & zero unsettled balance) |
| `POST` / `GET` | `/households/{id}/admin-transfer` · `/admin-transfers/me` · `/{id}/respond` | Consent-based admin transfer |
| `POST` / `GET` / `DELETE` | `/households/{id}/invitations` · `/me` · `/preview` · `/{invId}` | Hashed 48h invitation lifecycle |
| `POST` / `GET` / `PATCH` / `DELETE` | `/households/join-requests` · `/{id}/join-requests` | Join request workflow (`PESSIMISTIC_WRITE` lock) |
| `GET` / `PUT` / `POST` | `/households/{id}/rules` · `/import-from-listing` | House rules |
| `GET` | `/households/{id}/activity?cursor=&limit=20` | Activity feed |
| `GET` | `/group-compatibility/listings/{listingId}` · `/flatmates/{profileId}` | Privacy-safe group match & factor breakdown |

---

## 8. Shared Expenses, Balances & Settlements

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/expenses/preview` | Live split preview in integer paise |
| `POST` / `GET` | `/expenses` | Create expense (idempotent) / filtered list |
| `GET` / `PUT` / `DELETE` | `/expenses/{expenseId}` | Details + revisions, compensating edit/reversal |
| `POST` | `/expenses/{expenseId}/confirm-payer` · `/reject-payer` | Payer confirmation |
| `GET` | `/expenses/categories` | Expense categories |
| `GET` | `/balances/me` · `/summary` · `/breakdown` · `/suggestions` | Net balances, ledger entries & greedy debt simplification |
| `POST` / `GET` | `/settlements` · `/{settlementId}` | Record external settlement (`PENDING_CONFIRMATION`) / list |
| `POST` | `/settlements/{settlementId}/confirm` · `/reject` · `/cancel` | Receiver confirmation / rejection / payer cancel |
| `POST` | `/settlements/{settlementId}/corrections` · `/corrections/{id}/confirm|reject` | Mutually approved compensating reversals |
| `GET` | `/expenses/reports/summary` · `/categories` · `/monthly` | Spending analytics |

---

## 9. Household Tasks, Schedules & Swaps

| Method | Path | Description |
| --- | --- | --- |
| `POST` / `GET` | `/tasks` | Create / list (`scope=MINE\|ALL\|UNASSIGNED`) |
| `GET` | `/tasks/summary` · `/categories` · `/suggestions` · `/calendar` | Summary, categories, suggestions & calendar |
| `GET` / `PUT` / `DELETE` | `/tasks/{taskId}` | Details, update & delete (`THIS_OCCURRENCE` \| `THIS_AND_FUTURE`) |
| `POST` | `/tasks/{taskId}/claim` · `/assign` · `/start` · `/complete` · `/reopen` | Lifecycle actions |
| `GET` | `/tasks/{taskId}/activities` | Activity log |
| `POST` / `GET` / `PUT` | `/task-schedules` · `/{id}` | Recurring Round Robin schedules |
| `POST` | `/task-schedules/{id}/pause` · `/resume` · `/end` | Schedule lifecycle |
| `GET` | `/task-schedules/{id}/preview?count=4` | Projected rotation preview |
| `POST` / `GET` | `/task-swaps` · `/{swapId}/accept|reject|cancel` | Mutual consent swap requests |
| `GET` | `/tasks/reports/summary` · `/members` · `/categories` | Contribution insights |

---

## 10. Personalised Dashboard (`/api/v1/dashboard`)

All responses include `Cache-Control: private, no-store`.

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/dashboard?months=&scope=&weekStart=&timezone=` | Full 4-section aggregated payload |
| `GET` | `/dashboard/summary?timezone=` | Dynamic greeting, location & summary |
| `GET` | `/dashboard/attention?page=&size=&category=&expand=` | Priority-sorted actionable pending items |
| `GET` | `/dashboard/financial?months=&scope=` | Net balance, allocated spending & Recharts time series |
| `GET` | `/dashboard/planner?weekStart=` | 7-day Monday–Sunday task planner |

---

## 11. Isolated Administration Portal (`/api/v1/admin`)

Requires `aud=flatsync-admin` JWT + active `admin_sessions` row validated on every request by `AdminLiveSessionFilter`. See [ADMIN_SECURITY.md](./ADMIN_SECURITY.md) for the full permissions matrix.

| Area | Base Path | Access |
| --- | --- | --- |
| Admin Auth & OTP | `/admin/auth` (`login`, `verify-otp`, `session`, `refresh`, `logout`, `change-initial-password`, `change-password`, `forgot-password`, `verify-reset-otp`, `reset-password`, `activate`) | Isolated admin auth |
| Dashboard & Analytics | `/admin/dashboard`, `/admin/analytics` | `ADMIN`, `SUPER_ADMIN` |
| Users & Moderation | `/admin/users` | `ADMIN`, `SUPER_ADMIN` |
| Property Moderation | `/admin/properties` | `ADMIN`, `SUPER_ADMIN` |
| Households (privacy-safe) | `/admin/households` | `ADMIN`, `SUPER_ADMIN` |
| Reports & Cases | `/admin/reports` | `ADMIN`, `SUPER_ADMIN` |
| Announcements | `/admin/announcements` | `ADMIN`, `SUPER_ADMIN` |
| Admin Notifications | `/admin/notifications` | `ADMIN`, `SUPER_ADMIN` |
| Administrator Management | `/admin/administrators` | `SUPER_ADMIN` only |
| Complete Audit Logs | `/admin/audit-logs` | `SUPER_ADMIN` only |
| Platform Settings | `/admin/settings` | `SUPER_ADMIN` only |
