# FR-57 Master data

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/admin/fr57_master_data` |
| Java package | `lk.timbertrack.admin.fr57_master_data` |
| Frontend folder | `src/modules/audit-admin/fr-57-master-data` in timber-frontend |
| Branch | `feature/fr-57-master-data` |
| Owner (week plan) | D02 |
| Permission area | `USERS_SETTINGS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/master-data/species | USERS_SETTINGS.READ | Works | List admin.species (paging, filters, sort, q) |
| GET | /api/v1/master-data/species/{id} | USERS_SETTINGS.READ | Works | Get one row |
| POST | /api/v1/master-data/species | USERS_SETTINGS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/master-data/species/{id} | USERS_SETTINGS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/master-data/volume-settings | USERS_SETTINGS.READ | Works | List admin.volume_settings (paging, filters, sort, q) |
| GET | /api/v1/master-data/volume-settings/{id} | USERS_SETTINGS.READ | Works | Get one row |
| POST | /api/v1/master-data/volume-settings | USERS_SETTINGS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/master-data/volume-settings/{id} | USERS_SETTINGS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/master-data/volume-settings/{id}/submit | USERS_SETTINGS.UPDATE | Works + TODO checks | DRAFT → PENDING. Send the settings for approval. |
| POST | /api/v1/master-data/volume-settings/{id}/approve | USERS_SETTINGS.APPROVE | Works + TODO checks | PENDING → APPROVED. Approve new volume settings. BR-07: approver must not be the maker. BR-13: retire the previous APPROVED row in the same transaction. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `admin.species` | `Species` | `domain/Species.java` |
| `admin.volume_settings` | `VolumeSetting` | `domain/VolumeSetting.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__admin_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-13** one approved volume formula (Smalian / Huber / Newton) and rounding for every m³: `businessrules/br13_volume_method/VolumeCalculator.java`
- **BR-15** volumes are compared on the same bark basis (over or under bark): `businessrules/br15_bark_basis/BarkBasisRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/SpeciesService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/SpeciesService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/VolumeSettingService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/VolumeSettingService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/VolumeSettingService.java` → `submit`: Send the settings for approval.
- [ ] `service/VolumeSettingService.java` → `approve`: call BR-07, BR-13 before the status changes. Approve new volume settings. BR-07: approver must not be the maker. BR-13: retire the previous APPROVED row in the same transaction.
- [ ] Tests: add `src/test/java/lk/timbertrack/admin/fr57_master_data/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-57)` and `NotImplementedYetException`.

## Folder layout

```
fr57_master_data/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/audit-admin/fr-57-master-data` works against your endpoints.
