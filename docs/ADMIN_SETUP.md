# FlatSync Administration Portal — Setup & Recovery Guide

## 1. Architecture & URLs
- Normal user portal: `http://localhost:5173` (`flatsync-frontend/`)
- Administration portal: `http://localhost:5174` (`flatsync-admin/`)
- Shared Spring Boot backend: `http://localhost:8080` (`flatsync-backend/`)
- Database: PostgreSQL (Flyway migration `V17__create_admin_portal_module.sql`)

Production URLs are configured via `FRONTEND_URL`, `ADMIN_FRONTEND_URL`, and `CORS_ALLOWED_ORIGINS` (never hardcoded).

## 2. Running the Administration Portal
```powershell
cd flatsync-admin
npm ci
npm run dev
```
The dev server starts on `http://localhost:5174`.

## 3. Required Environment Variables for One-Time Super Admin Bootstrap
Bootstrap is **disabled by default**. Set these environment variables only for the initial startup:

| Variable | Description | Example Placeholder |
|----------|-------------|---------------------|
| `FLATSYNC_SUPER_ADMIN_BOOTSTRAP_ENABLED` | Enable one-time initialization | `true` |
| `FLATSYNC_SUPER_ADMIN_NAME` | Full name (2–100 chars) | `Platform Owner` |
| `FLATSYNC_SUPER_ADMIN_EMAIL` | Valid email address not already in `users` | `superadmin@example.com` |
| `FLATSYNC_SUPER_ADMIN_PASSWORD` | Initial password (12–128 chars, upper, lower, digit, symbol) | `<STRONG_INITIAL_PASSWORD>` |

### Windows (PowerShell — current session)
```powershell
$env:FLATSYNC_SUPER_ADMIN_BOOTSTRAP_ENABLED="true"
$env:FLATSYNC_SUPER_ADMIN_NAME="Platform Owner"
$env:FLATSYNC_SUPER_ADMIN_EMAIL="superadmin@example.com"
$env:FLATSYNC_SUPER_ADMIN_PASSWORD="<STRONG_INITIAL_PASSWORD>"
```

### IntelliJ IDEA
`Run → Edit Configurations → FlatSyncApplication → Environment variables` → paste the four variables separated by semicolons.

### Eclipse
`Run → Run Configurations → Java Application → FlatSyncApplication → Environment tab → Add...` for each variable.

## 4. First Startup & Verification in PostgreSQL
1. Start Spring Boot (`mvn spring-boot:run` or `java -jar target\flatsync-backend-1.0.0.jar --spring.profiles.active=dev,local`).
2. Flyway applies `V17`, then `SuperAdminInitializer` creates the single `SUPER_ADMIN` row with `must_change_password = true`.
3. Verify in PostgreSQL:
```sql
SELECT id, full_name, email, role, account_status, email_verified, must_change_password
FROM users
WHERE role = 'SUPER_ADMIN';
```

## 5. Disable Bootstrap Immediately After Creation
Unset `FLATSYNC_SUPER_ADMIN_PASSWORD` and set:
```powershell
$env:FLATSYNC_SUPER_ADMIN_BOOTSTRAP_ENABLED="false"
Remove-Item Env:FLATSYNC_SUPER_ADMIN_PASSWORD
```
Subsequent startups never overwrite the Super Admin password or require bootstrap variables.

## 6. First Login & Mandatory Password Replacement
1. Open `http://localhost:5174/login` and sign in with the bootstrap email & password.
2. Enter the 6-digit email OTP (`ADMIN_LOGIN_OTP`).
3. You are automatically redirected to `/change-initial-password`. All other `/api/v1/admin/**` endpoints return `403 PASSWORD_CHANGE_REQUIRED` until replaced.
4. Set a new password (different from the initial password). All sessions are revoked and you sign in fresh.

## 7. Inviting Additional Administrators
1. Log in as `SUPER_ADMIN` → **Administrators** → **Add Admin**.
2. Enter full name and email (not already registered in `users`).
3. The invitee receives a 24-hour single-use activation link (`/activate?token=...`) to set their own password.

## 8. Changing & Recovering Passwords
- **Change password**: `My Account → Security → Change password` (requires current password + `ADMIN_CHANGE_PASSWORD` email OTP). Revokes all sessions.
- **Forgot password**: `/forgot-password` → email → `ADMIN_PASSWORD_RESET` OTP → short-lived single-use reset token → new password. Suspended/deactivated accounts cannot regain access via password reset.
- **Controlled Super Admin recovery** (if email access is lost): Connect directly to PostgreSQL with owner credentials, generate a fresh BCrypt hash (cost 12) offline, update `password_hash`, set `must_change_password = true`, and revoke rows in `admin_sessions` / `admin_refresh_tokens`.
