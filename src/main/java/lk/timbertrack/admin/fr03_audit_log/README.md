# FR-03 Audit log

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/admin/fr03_audit_log` |
| Java package | `lk.timbertrack.admin.fr03_audit_log` |
| Frontend folder | `src/modules/audit-admin/fr-03-audit-log` in timber-frontend |
| Branch | `feature/fr-03-audit-log` |
| Owner (week plan) | D02 |
| Permission area | `USERS_SETTINGS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/audit-logs | USERS_SETTINGS.READ | Works | List admin.audit_log (paging, filters, sort, q) |
| GET | /api/v1/audit-logs/{id} | USERS_SETTINGS.READ | Works | Get one row |
| GET | /api/v1/audit-logs/export | USERS_SETTINGS.READ | 501 TODO | Download the filtered audit log as CSV. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `admin.audit_log` | `AuditLogEntry` | `domain/AuditLogEntry.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__admin_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/AuditLogExtrasService.java` → `exportCsv` (now 501): Download the filtered audit log as CSV. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/admin/fr03_audit_log/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-03)` and `NotImplementedYetException`.

## Folder layout

```
fr03_audit_log/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/audit-admin/fr-03-audit-log` works against your endpoints.
