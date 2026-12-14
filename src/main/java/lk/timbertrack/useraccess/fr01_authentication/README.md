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
| POST | /api/v1/auth/login | public | Works | Sign in (session cookie tms_session), locks after 5 failures for 15 min |
| POST | /api/v1/auth/logout | signed in | Works | Sign out |
| GET | /api/v1/auth/me | signed in | Works | Current user, roles and permissions |
| POST | /api/v1/auth/password/change | signed in | Works | Change own password (last 5 not reused) |
| POST | /api/v1/auth/password/forgot | public | 501 TODO | E-mail a reset link (token in auth.password_reset_tokens) |
| POST | /api/v1/auth/password/reset | public | 501 TODO | Set a new password with the reset token |
| POST | /api/v1/auth/mfa/enrol | signed in | 501 TODO | Start TOTP enrolment (auth.user_mfa) |
| POST | /api/v1/auth/mfa/verify | signed in | 501 TODO | Confirm a TOTP code |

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

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/AuthService.java` → forgot / reset password: create a token (store only its SHA-256 hash), e-mail the link, expire it after 30 minutes, use it once.
- [ ] `service/AuthService.java` → MFA enrol / verify with `dev.samstevens.totp` (secret stored encrypted in auth.user_mfa).
- [ ] Tests: add `src/test/java/lk/timbertrack/useraccess/fr01_authentication/` tests for every endpoint you finish (see docs/08-testing.md).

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
