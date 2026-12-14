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
| GET | /api/v1/users | USERS_SETTINGS.READ | Works | List auth.users (paging, filters, sort, q) |
| GET | /api/v1/users/{id} | USERS_SETTINGS.READ | Works | Get one row |
| POST | /api/v1/users | USERS_SETTINGS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/users/{id} | USERS_SETTINGS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/users/{id}/lock | USERS_SETTINGS.UPDATE | Works + TODO checks | ACTIVE → LOCKED. Lock a user account. |
| POST | /api/v1/users/{id}/unlock | USERS_SETTINGS.UPDATE | Works + TODO checks | LOCKED → ACTIVE. Unlock a user account. |
| POST | /api/v1/users/{id}/deactivate | USERS_SETTINGS.UPDATE | Works + TODO checks | ACTIVE/LOCKED → DEACTIVATED. Deactivate a user (BR-09: users are never deleted). |
| GET | /api/v1/users/{id}/roles | USERS_SETTINGS.READ | Works | Role ids of a user |
| PUT | /api/v1/users/{id}/roles | USERS_SETTINGS.UPDATE | Works | Replace the roles of a user |
| GET | /api/v1/roles | USERS_SETTINGS.READ | Works | List auth.roles (paging, filters, sort, q) |
| GET | /api/v1/roles/{id} | USERS_SETTINGS.READ | Works | Get one row |
| POST | /api/v1/roles | USERS_SETTINGS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/roles/{id} | USERS_SETTINGS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/roles/{id}/permissions | USERS_SETTINGS.READ | Works | List auth.role_permissions |
| POST | /api/v1/roles/{id}/permissions | USERS_SETTINGS.UPDATE | Works + TODO checks | Add a auth.role_permissions row |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/UserService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/UserService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/UserService.java` → `lock`: Lock a user account.
- [ ] `service/UserService.java` → `unlock`: Unlock a user account.
- [ ] `service/UserService.java` → `deactivate`: Deactivate a user (BR-09: users are never deleted).
- [ ] `service/RoleService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/RoleService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/RoleService.java` → `addRolePermission`: check the parent status allows new permissions.
- [ ] Tests: add `src/test/java/lk/timbertrack/useraccess/fr02_user_management/` tests for every endpoint you finish (see docs/08-testing.md).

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
