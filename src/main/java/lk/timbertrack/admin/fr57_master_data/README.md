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

Frontend: `src/modules/audit-admin/fr-57-master-data`. Species are addressed by **code**. Every signed-in user may read.

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/master-data/species | signed in | Species with usage counts; filters q, status=all/active/inactive, protection=all/protected/other |
| GET | /api/v1/master-data/species/summary | signed in | Active species and protected count |
| GET | /api/v1/master-data/species/{code} | signed in | One species with where it is used (FR-57.2) |
| POST | /api/v1/master-data/species | USERS_SETTINGS.CREATE | Add; 409 DUPLICATE_CODE (codes are never reused) |
| PUT | /api/v1/master-data/species/{code} | USERS_SETTINGS.UPDATE | Edit everything except the code |
| POST | /api/v1/master-data/species/{code}/deactivate | USERS_SETTINGS.UPDATE | Reason required; 409 SPECIES_IN_USE with open permits or stock on hand |
| POST | /api/v1/master-data/species/{code}/reactivate | USERS_SETTINGS.UPDATE | Reactivate |
| GET | /api/v1/master-data/volume-settings | signed in | Method, bark basis, units, by-product rule, lockedSince (BR-13, BR-15) |
| PUT | /api/v1/master-data/volume-settings | USERS_SETTINGS.APPROVE | Save; 409 VOLUME_SETTINGS_LOCKED when method, bark basis or diameter unit change after the first log |
| GET | /api/v1/master-data/tax-rates | signed in | All rates; status PENDING, SCHEDULED, ACTIVE, EXPIRED or REJECTED |
| POST | /api/v1/master-data/tax-rates | USERS_SETTINGS.CREATE | Propose a rate; 409 DUPLICATE_CODE, 422 TAX_RATE_DATE |
| POST | /api/v1/master-data/tax-rates/{id}/approve | USERS_SETTINGS.APPROVE | Another user than the creator (BR-07); ends the rate it replaces |
| POST | /api/v1/master-data/tax-rates/{id}/reject | USERS_SETTINGS.APPROVE | Reject or withdraw, with a reason |

| GET | /api/v1/master-data/grades | signed in | Grades with the approved price factor |
| POST | /api/v1/master-data/grades | USERS_SETTINGS.CREATE | Add; 409 DUPLICATE_CODE |
| PUT | /api/v1/master-data/grades/{id} | USERS_SETTINGS.UPDATE | Edit, deactivate or reactivate; code and kind cannot change |
| GET | /api/v1/master-data/grade-rules | signed in | Limits in force and any change waiting |
| POST | /api/v1/master-data/grade-rules | USERS_SETTINGS.UPDATE | Submit new limits; 409 APPROVAL_PENDING, 422 GRADE_RULES |
| POST | /api/v1/master-data/grade-rules/{id}/approve | USERS_SETTINGS.APPROVE | Another user than the submitter (BR-07) |
| POST | /api/v1/master-data/grade-rules/{id}/reject | USERS_SETTINGS.APPROVE | Reject or withdraw, with a reason |
| GET | /api/v1/master-data/protected-species | signed in | Register with legal reference, date, approver and refused attempts |
| GET, POST, PUT | /api/v1/master-data/units | signed in to read; CREATE / UPDATE | Units of measure; 409 DUPLICATE_CODE, UNIT_IN_USE |
| GET, POST, PUT | /api/v1/master-data/product-sizes | signed in to read; CREATE / UPDATE | Standard sizes with the m³ of one piece |
| GET, POST, PUT | /api/v1/master-data/reason-codes | signed in to read; CREATE / UPDATE | Five reason lists; use this year where records keep a code |
| POST | /api/v1/master-data/species-import | USERS_SETTINGS.CREATE | `dryRun` checks each row; existing species are never changed |
| GET | /api/v1/master-data/changes/pending | USERS_SETTINGS.READ | Tax rates and grade rules waiting for a second person |
| GET | /api/v1/master-data/changes/history | USERS_SETTINGS.READ | Audit entries of the lists, newest first |

Margin targets (S-28.7) are FR-49's `/api/v1/finance/profitability/margin-targets` (INVOICES_PAYMENTS).
Account mapping (S-27.3) belongs to FR-48; its export template (S-27.8) is not built.
The reason flags (needs approval, needs photo), units and product sizes are not read by other modules yet.

The protected species register is FR-13's list and endpoints (`/api/v1/site-tree/protected-species`), which add and change
entries. While a species is PROTECTED there, the species form cannot remove its protection (409 PROTECTED_BY_REGISTER).

Storage locations are FR-30's table and endpoints (`/api/v1/inventory/stock-by-location/locations`), which FR-57 maintains:
`capacityM3`, unique code (409 DUPLICATE_LOCATION_CODE), no parent loops (422 INVALID_PARENT), and no deactivating a place
that holds stock or active places (409 LOCATION_IN_USE).

Every change is audited with old and new values (FR-57.4).

## For other modules

- `SpeciesService.byId(id)`, `find(codeOrName)` (case and spaces ignored, BR-02), `activeRefs()` return `SpeciesRef`
  (id, code, name, protectedSpecies, specialPermit, active).
- `TaxRateService.vatRateOn(date)` is the approved local VAT rate that day; invoices (FR-39) use it.
- `ProtectedAttemptLog.record(...)` / `recordTree(...)`: call it just before refusing a protected species (BR-02), so the
  register counts the attempt. FR-05, FR-12, FR-16 and FR-19 do.
- `VolumeSettingService.current()` returns the method (`VolumeCalculator.Formula`), bark basis, diameter unit, rounding scale
  and by-product rule. Calculate volumes with `VolumeCalculator` and this method; check bases with `BarkBasisRule`.

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `admin.species` | `Species` | `domain/Species.java` |
| `admin.volume_settings` | `VolumeSetting` | `domain/VolumeSetting.java` |
| `admin.tax_rates` | (plain SQL) | `service/TaxRateService.java` |
| `admin.grades`, `admin.grade_rule_sets` | (plain SQL) | `service/GradeService.java` |
| `site.protected_attempts` | (plain SQL) | `service/ProtectedAttemptLog.java` |
| `admin.units` | (plain SQL) | `service/UnitService.java` |
| `admin.product_sizes` | (plain SQL) | `service/ProductSizeService.java` |
| `admin.reason_codes` | (plain SQL) | `service/ReasonCodeService.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__admin_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-13** one approved volume formula (Smalian / Huber / Newton) and rounding for every m³: `businessrules/br13_volume_method/VolumeCalculator.java`
- **BR-15** volumes are compared on the same bark basis (over or under bark): `businessrules/br15_bark_basis/BarkBasisRule.java`

Call the rule class from your service. Never copy its logic.

## Status

Done, with tests in `src/test/java/lk/timbertrack/admin/fr57_master_data/`. Migration `V2026_12_15_1200__fr57_species_and_volume_fields.sql`.
Open (PDD 3.4, R6): the client's real species list and protected species; an approved "unlock" for the BR-13 lock.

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
