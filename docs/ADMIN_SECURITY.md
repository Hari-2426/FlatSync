# FlatSync Administration — Security & Permissions Matrix

## Authentication & Isolation
- Separate JWT audience: `flatsync-admin` (`token_use = admin_access`). Normal `flatsync-web` JWTs are rejected on `/api/v1/admin/**`, and `flatsync-admin` JWTs are rejected on normal-user routes.
- Separate HttpOnly cookies: `flatsync_admin_session` and `flatsync_admin_refresh_token` (`Path=/api/v1/admin/auth`).
- Mandatory email OTP verification (`ADMIN_LOGIN_OTP`) before any admin session is issued.
- `AdminLiveSessionFilter` validates on every request: active unrevoked `admin_sessions` row, `users.account_status == ACTIVE`, platform role, and `must_change_password == false` (except password-change/me/logout/session/refresh).
- Platform admins attempting to log in through the normal user login page receive the generic invalid-credentials error.
- No public admin or Super Admin registration endpoints exist.
- Append-only `admin_audit_logs` automatically redacts passwords, OTPs, tokens, cookies, and secrets.
- Database partial unique index `uq_users_single_super_admin` guarantees at most one `SUPER_ADMIN`.

## Permissions Matrix

| Capability | USER | ADMIN | SUPER_ADMIN |
|------------|------|-------|-------------|
| Normal FlatSync app & household admin roles | Yes | No (isolated) | No (isolated) |
| Access `/api/v1/admin/**` portal | Denied | Yes | Yes |
| Admin Dashboard & Platform Analytics | Denied | Yes | Yes |
| User Inspection & Moderation | Denied | Yes | Yes |
| Property Moderation (`CLEAR/HIDDEN/REMOVED`) | Denied | Yes | Yes |
| Privacy-Safe Household Metadata | Denied | Yes | Yes |
| Reports & Moderation History | Denied | Yes | Yes |
| Announcements (Draft/Preview/Publish/Archive) | Denied | Yes | Yes |
| Own Activity & My Account | Denied | Yes | Yes |
| Administrator Management (`/administrators`) | Denied | Denied | Yes |
| Complete Audit Logs (`/audit-logs`) | Denied | Denied | Yes |
| Platform Settings (`/platform-settings`) | Denied | Denied | Yes |
