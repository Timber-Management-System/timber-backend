# FR-02 User management

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/useraccess/fr02_user_management` |
| Java package | `lk.timbertrack.useraccess.fr02_user_management` |
| Frontend folder | `src/modules/user-access/fr-02-user-management` in timber-frontend |
| Branch | `feature/fr-02-user-management` |
| Owner (week plan) | D01 |
| Permission area | `USERS_SETTINGS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/users | USERS_SETTINGS.READ | Works | List auth.users: paging, sort, `q` or `search`, `role` (code), `status`, `siteTeam` and other filters |
| GET | /api/v1/users/{id} | USERS_SETTINGS.READ | Works | Get one row (with main role, roles and MFA state) |
| POST | /api/v1/users | USERS_SETTINGS.CREATE | Works | Create: unique e-mail and employee ID, `role`, `password` or `sendInvite`, `forcePasswordChange`, `requireMfa`, `active` |
| PUT | /api/v1/users/{id} | USERS_SETTINGS.UPDATE | Works | Partial update with version, including `role` and `active` (deactivate / reactivate) |
| POST | /api/v1/users/{id}/lock | USERS_SETTINGS.UPDATE | Works | ACTIVE → LOCKED, ends their sessions. Not your own account; not the last admin |
| POST | /api/v1/users/{id}/unlock | USERS_SETTINGS.UPDATE | Works | LOCKED → ACTIVE, or clears a 5-wrong-passwords lock |
| POST | /api/v1/users/{id}/deactivate | USERS_SETTINGS.UPDATE | Works | ACTIVE/LOCKED → DEACTIVATED, reason required, ends their sessions (BR-09: never deleted) |
| POST | /api/v1/users/{id}/reactivate | USERS_SETTINGS.UPDATE | Works | DEACTIVATED → ACTIVE |
| POST | /api/v1/users/{id}/reset-password | USERS_SETTINGS.UPDATE | Works | `method` link (e-mail a code) or temporary (set a password); optional `unlock`, `forceChange` |
| GET | /api/v1/users/{id}/open-items | USERS_SETTINGS.READ | Works | Open customer cases and processing orders still assigned to the user (FR-02.6) |
| GET | /api/v1/users/{id}/roles | USERS_SETTINGS.READ | Works | Role ids of a user |
| PUT | /api/v1/users/{id}/roles | USERS_SETTINGS.UPDATE | Works | Replace the roles of a user |
| GET | /api/v1/roles | USERS_SETTINGS.READ | Works | List auth.roles with user counts (paging, filters, sort, q) |
| GET | /api/v1/roles/{id} | USERS_SETTINGS.READ | Works | Get one row |
| POST | /api/v1/roles | USERS_SETTINGS.CREATE | Works | Create a custom role from `code` or `name`; `copyFrom` copies another role's permissions (FR-01.25) |
| PUT | /api/v1/roles/{id} | USERS_SETTINGS.UPDATE | Works | Partial update with version; built-in roles keep their code and stay active |
| GET | /api/v1/roles/{id}/permissions | USERS_SETTINGS.READ | Works | List auth.role_permissions |
| POST | /api/v1/roles/{id}/permissions | USERS_SETTINGS.UPDATE | Works | Add one area row |
| PUT | /api/v1/roles/{id}/permissions | USERS_SETTINGS.UPDATE | Works | Set several areas at once; the Administrator role cannot be changed |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

It works on the FR-01 tables (`auth.users`, `auth.roles`, `auth.role_permissions`, `auth.user_roles`). The columns are in
`V2026_12_14_0902__auth_tables.sql` and `V2026_12_15_0300__fr01_user_profile_and_mfa.sql`.

## Error codes

`EMAIL_TAKEN` 409, `EMPLOYEE_ID_TAKEN` 409, `LAST_ADMIN` 409, `OWN_ACCOUNT` 409, `ROLE_EXISTS` 409, `PASSWORD_POLICY` 400
(enum `useraccess/fr01_authentication/service/AuthErrorCode.java`).
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [x] `service/UserService.java` → create: EMAIL_TAKEN, EMPLOYEE_ID_TAKEN, password policy, invite e-mail, role.
- [x] `service/UserService.java` → update: role, deactivate / reactivate through `active`, forced password change.
- [x] `service/UserService.java` → lock / unlock / deactivate / reactivate, OWN_ACCOUNT, LAST_ADMIN (FR-02.7), sessions ended.
- [x] `service/UserService.java` → admin password reset (FR-02.5) and open items (FR-02.6).
- [x] `service/RoleService.java` → codes (ROLE_EXISTS), built-in roles protected, copy permissions, set permissions, audit.
- [x] Tests: `src/test/java/lk/timbertrack/useraccess/fr02_user_management/UserManagementIntegrationTest.java`.

Find every place quickly: search the package for `TODO(FR-02)` and `NotImplementedYetException`.

## Folder layout

```
fr02_user_management/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/user-access/fr-02-user-management` works against your endpoints.
