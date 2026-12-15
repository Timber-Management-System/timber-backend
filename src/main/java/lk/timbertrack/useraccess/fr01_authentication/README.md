# FR-01 Authentication and roles

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/useraccess/fr01_authentication` |
| Java package | `lk.timbertrack.useraccess.fr01_authentication` |
| Frontend folder | `src/modules/user-access/fr-01-authentication` in timber-frontend |
| Branch | `feature/fr-01-authentication` |
| Owner (week plan) | Lead A - @chathuka55 |
| Permission area | `USERS_SETTINGS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/auth/csrf | public | Works | Sets the XSRF-TOKEN cookie |
| POST | /api/v1/auth/login | public | Works | Sign in with e-mail or employee ID; `remember` keeps the session 30 days. Answers `next: DONE` (user fields follow) or `next: MFA`. Locks after 5 failures for 15 min |
| POST | /api/v1/auth/mfa/verify | public | Works | Finishes a sign-in with the authenticator or backup code (`trustDevice` skips MFA on this browser for 30 days); when signed in, confirms enrolment |
| POST | /api/v1/auth/mfa/enrol | signed in | Works | Start TOTP set-up: QR code, secret and 10 backup codes (shown once) |
| POST | /api/v1/auth/logout | signed in | Works | Sign out |
| GET | /api/v1/auth/me | signed in | Works | Current user, main role, roles, permissions, MFA state, mustChangePassword |
| POST | /api/v1/auth/password/change | signed in | Works | Change own password (policy, last 5 not reused) |
| POST | /api/v1/auth/password/forgot | public | Works | E-mail a 6-digit code (30 min, single use); 202 whether or not the e-mail exists |
| POST | /api/v1/auth/password/reset | public | Works | Set a new password with the e-mailed code |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `auth.users` | `UserAccount` | `domain/UserAccount.java` |
| `auth.roles` | `Role` | `domain/Role.java` |
| `auth.role_permissions` | `RolePermission` | `domain/RolePermission.java` |
| `auth.user_mfa` | `UserMfa` | `domain/UserMfa.java` |
| `auth.trusted_devices` | `TrustedDevice` | `domain/TrustedDevice.java` |
| `auth.password_history` | `PasswordHistory` | `domain/PasswordHistory.java` |
| `auth.password_reset_tokens` | `PasswordResetToken` | `domain/PasswordResetToken.java` |
| `auth.login_attempts` | `LoginAttempt` | `domain/LoginAttempt.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__auth_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Error codes

`INVALID_CREDENTIALS` 401, `ACCOUNT_LOCKED` 423, `ACCOUNT_DEACTIVATED` 403, `INVALID_CODE` 400, `PASSWORD_POLICY` 400,
`WRONG_CURRENT_PASSWORD` 400, `PASSWORD_CHANGE_REQUIRED` 403 (enum `service/AuthErrorCode.java`, names match the frontend).

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [x] `service/PasswordResetService.java` → forgot / reset password: 6-digit code, only SHA-256 stored, 30 minutes, single use, cancelled after 5 wrong codes.
- [x] `service/MfaService.java` → MFA enrol / verify with `dev.samstevens.totp` (secret AES-GCM encrypted with `TT_MFA_ENCRYPTION_KEY`), backup codes, trusted devices.
- [x] `service/AuthService.java` → sign in with e-mail or employee ID, remember me, MFA step, audit of sign-in, failed sign-in and sign-out.
- [x] `service/PasswordPolicy.java` → 8+ characters with an upper-case letter, a number and a symbol (FR-01.11).
- [x] `api/PasswordChangeGuard.java` → users flagged "must change password" can only use /auth until they do (FR-01.12).
- [x] Tests: `src/test/java/lk/timbertrack/useraccess/fr01_authentication/AuthenticationIntegrationTest.java`.
- [ ] Later: list and sign out own device sessions (FR-01.9), own profile `GET/PUT /auth/me/profile` (FR-01.13).

Find every place quickly: search the package for `TODO(FR-01)` and `NotImplementedYetException`.

## Folder layout

```
fr01_authentication/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/user-access/fr-01-authentication` works against your endpoints.
