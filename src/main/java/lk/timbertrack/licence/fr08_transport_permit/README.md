# FR-08 Transport permit

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr08_transport_permit` |
| Java package | `lk.timbertrack.licence.fr08_transport_permit` |
| Frontend folder | `src/modules/licence-permit/fr-08-transport-permit` in timber-frontend |
| Branch | `feature/fr-08-transport-permit` |
| Owner (week plan) | D05 |
| Permission area | `LICENCES_PERMITS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/licence-permit/transport-permits | LICENCES_PERMITS.READ | Works | List licence.transport_permits (paging, filters, sort, q) |
| GET | /api/v1/licence-permit/transport-permits/{id} | LICENCES_PERMITS.READ | Works | Get one row |
| POST | /api/v1/licence-permit/transport-permits | LICENCES_PERMITS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/licence-permit/transport-permits/{id} | LICENCES_PERMITS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/licence-permit/transport-permits/{id}/submit | LICENCES_PERMITS.UPDATE | Works + TODO checks | DRAFT/REJECTED → PENDING. Send for approval. BR-06: the felling permit must be ACTIVE. |
| POST | /api/v1/licence-permit/transport-permits/{id}/approve | LICENCES_PERMITS.APPROVE | Works + TODO checks | PENDING → ACTIVE. Approve. BR-07: approver must not be the maker. |
| POST | /api/v1/licence-permit/transport-permits/{id}/reject | LICENCES_PERMITS.APPROVE | Works + TODO checks | PENDING → REJECTED. Reject with a reason. |
| POST | /api/v1/licence-permit/transport-permits/{id}/cancel | LICENCES_PERMITS.APPROVE | Works + TODO checks | DRAFT/PENDING/ACTIVE → CANCELLED. Cancel the permit. |
| GET | /api/v1/licence-permit/transport-permits/{id}/logs | LICENCES_PERMITS.READ | Works | List licence.transport_permit_logs |
| POST | /api/v1/licence-permit/transport-permits/{id}/logs | LICENCES_PERMITS.UPDATE | Works + TODO checks | Add a licence.transport_permit_logs row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `licence.transport_permits` | `TransportPermit` | `domain/TransportPermit.java` |
| `licence.transport_permit_logs` | `TransportPermitLog` | `domain/TransportPermitLog.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__licence_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-04** a trip needs an ACTIVE transport permit valid on the day, within its m³: `businessrules/br04_transport_permit/TransportPermitRule.java`
- **BR-06** expired or suspended licences and permits block new work: `businessrules/br06_expired_licence_block/ExpiredLicenceBlockRule.java`
- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/TransportPermitService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/TransportPermitService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/TransportPermitService.java` → `submit`: call BR-06 before the status changes. Send for approval. BR-06: the felling permit must be ACTIVE.
- [ ] `service/TransportPermitService.java` → `approve`: call BR-07 before the status changes. Approve. BR-07: approver must not be the maker.
- [ ] `service/TransportPermitService.java` → `reject`: Reject with a reason.
- [ ] `service/TransportPermitService.java` → `cancel`: Cancel the permit.
- [ ] `service/TransportPermitService.java` → `addTransportPermitLog`: check the parent status allows new logs.
- [ ] Tests: add `src/test/java/lk/timbertrack/licence/fr08_transport_permit/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-08)` and `NotImplementedYetException`.

## Folder layout

```
fr08_transport_permit/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/licence-permit/fr-08-transport-permit` works against your endpoints.
