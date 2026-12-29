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

Contract: timber-frontend `docs/api/audit-log.md`. Read only: there is no create, update or delete (FR-03.2, BR-09).

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/audit-logs | USERS_SETTINGS.READ | Done | Entries newest first; filters q, dateFrom, dateTo (Colombo days), user, module, action, recordId (FR-03.3) |
| GET | /api/v1/audit-logs/summary | USERS_SETTINGS.READ | Done | Events, distinct users, updates, approvals for the filter (FR-03.5) |
| GET | /api/v1/audit-logs/export | USERS_SETTINGS.READ | Done | CSV, UTF-8 with BOM, formula cells escaped, max 50,000 rows; the export is audited (FR-03.4) |
| GET | /api/v1/audit-logs/{id} | USERS_SETTINGS.READ | Done | One entry |

How an entry is built from an `admin.audit_log` row (`service/AuditLogQueryService.java`):

- **module**: from the schema (auth → Users, admin → System, licence → Permits, site/felling → Felling, transport → Transport,
  sawmill → Production, inventory → Inventory, sales → Sales, procurement → Procurement, finance → Finance, reporting → Reports).
- **action**: CREATE; APPROVE (approve, reject, verify, decision); DELETE (void, cancel, deactivate, archive, write-off, revoke);
  LOGIN (login, failed login, logout); everything else UPDATE. `detail` keeps the stored action (for example SUBMIT).
- **recordId**: the record's business code (`...No`, `...Code`, e-mail) from this row or the record's latest create/update row,
  otherwise the database id.
- **changes**: field-by-field difference of the old and new values; **reason**: the `reason` of the action.

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `admin.audit_log` | `AuditLogEntry` | `domain/AuditLogEntry.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__admin_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Status

Done: list, summary, export, tests in `src/test/java/lk/timbertrack/admin/fr03_audit_log/`.
Open decision (PDD 14.1): may Management and Auditor read the audit log too? Today it needs USERS_SETTINGS.READ.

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
