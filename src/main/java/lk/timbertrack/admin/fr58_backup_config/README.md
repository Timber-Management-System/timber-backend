# FR-58 Backup and system configuration

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/admin/fr58_backup_config` |
| Java package | `lk.timbertrack.admin.fr58_backup_config` |
| Frontend folder | `src/modules/audit-admin/fr-58-backup-config` in timber-frontend |
| Branch | `feature/fr-58-backup-config` |
| Owner (week plan) | D02 |
| Permission area | `USERS_SETTINGS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/backups | USERS_SETTINGS.READ | Works | List admin.backups (paging, filters, sort, q) |
| GET | /api/v1/backups/{id} | USERS_SETTINGS.READ | Works | Get one row |
| GET | /api/v1/backups/schedule | USERS_SETTINGS.READ | Works | List admin.backup_schedule (paging, filters, sort, q) |
| GET | /api/v1/backups/schedule/{id} | USERS_SETTINGS.READ | Works | Get one row |
| POST | /api/v1/backups/schedule | USERS_SETTINGS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/backups/schedule/{id} | USERS_SETTINGS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/backups/run | USERS_SETTINGS.UPDATE | 501 TODO | Start a manual pg_dump backup now (insert a RUNNING row, run the dump, update the row). |
| POST | /api/v1/backups/{id}/restore-check | USERS_SETTINGS.UPDATE | 501 TODO | Restore the backup into a scratch database and report whether it is usable. |
| GET | /api/v1/settings | USERS_SETTINGS.READ | Works | All system settings sections |
| PUT | /api/v1/settings/{section} | USERS_SETTINGS.UPDATE | Works | Replace one section (with version) |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `admin.backups` | `Backup` | `domain/Backup.java` |
| `admin.backup_schedule` | `BackupSchedule` | `domain/BackupSchedule.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__admin_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/BackupScheduleService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/BackupScheduleService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/BackupConfigExtrasService.java` → `runBackup` (now 501): Start a manual pg_dump backup now (insert a RUNNING row, run the dump, update the row). Replace `JsonNode` with a DTO record.
- [ ] `service/BackupConfigExtrasService.java` → `restoreCheck` (now 501): Restore the backup into a scratch database and report whether it is usable. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/admin/fr58_backup_config/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-58)` and `NotImplementedYetException`.

## Folder layout

```
fr58_backup_config/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/audit-admin/fr-58-backup-config` works against your endpoints.
