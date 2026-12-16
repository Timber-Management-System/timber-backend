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

Frontend: `src/modules/audit-admin/fr-58-backup-config` and `src/shared/lib/system-settings.ts`.

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/settings | USERS_SETTINGS.READ | Every section with its version |
| GET | /api/v1/settings/{section} | general: signed in; others USERS_SETTINGS.READ | The section's values (FR-58.6) |
| PUT | /api/v1/settings/{section} | USERS_SETTINGS.UPDATE | Save the values (or `{values, version}` for a 409 on a stale save); general, security, entry, transport validated |
| GET | /api/v1/backups | USERS_SETTINGS.READ | Register, newest first, filter `type` (FR-58.1) |
| GET | /api/v1/backups/summary | USERS_SETTINGS.READ | Last backup, next run, retention, storage used |
| POST | /api/v1/backups | USERS_SETTINGS.UPDATE | Run now: a MANUAL request for the backup container; 409 OPERATION_IN_PROGRESS (FR-58.2) |
| POST | /api/v1/backups/{id}/restore | USERS_SETTINGS.APPROVE | Password again + `RESTORE`; SAFETY backup first (FR-58.3) |
| GET | /api/v1/backups/{id}/download | USERS_SETTINGS.APPROVE | The dump file; audited (FR-58.4) |
| GET, PUT | /api/v1/backups/schedule | READ / UPDATE | Time, retention days, storage, failure e-mail (FR-58.5) |
| GET | /api/v1/internal/backups/pending | X-Backup-Token | For the backup container: requested backups and restores |
| POST | /api/v1/internal/backups/result, /{id}/restore-result | X-Backup-Token | The container reports results; failures notify administrators (`job-failed`) |

## How backups run

The API never runs `pg_dump` (SDD 6.12). The `backup` service in `deploy/compose.prod.yml` runs the nightly AUTO backup
at the scheduled time, polls `/internal/backups/pending` every 30 seconds for MANUAL/SAFETY backups and restores, and
reports each result with `TT_BACKUP_TOKEN`. Dump files older than the retention days are deleted; register rows stay (BR-09).
With `BACKUP_AGE_RECIPIENT` set, an age-encrypted copy goes to `/backups/offsite` for the off-server copy.
Caddy blocks `/api/v1/internal/*` from the internet.

Note: a restore replaces the whole database, including the backup register, so the register afterwards shows the state at
the time of that backup. The restore request and its result are in the audit log and the container log.

## For other modules

`SettingsService.entryDeadlineDays()` (BR-10), `transportTolerancePct()` (BR-11), `companyName()` (documents).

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

## Status

Done, with tests in `src/test/java/lk/timbertrack/admin/fr58_backup_config/`. Migration `V2026_12_15_1300__fr58_backup_requests_and_settings.sql`.
The security section's `passwordMinLength` is 8, what FR-01 enforces today; SEC-01 asks for 12 (owner to decide).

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
