# FR-20 Trips

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/transport/fr20_trips` |
| Java package | `lk.timbertrack.transport.fr20_trips` |
| Frontend folder | `src/modules/transport/fr-20-trips` in timber-frontend |
| Branch | `feature/fr-20-trips` |
| Owner (week plan) | D11 |
| Permission area | `TRANSPORT` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/transport/trips | TRANSPORT.READ | Works | List transport.trips (paging, filters, sort, q) |
| GET | /api/v1/transport/trips/{id} | TRANSPORT.READ | Works | Get one row |
| POST | /api/v1/transport/trips | TRANSPORT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/transport/trips/{id} | TRANSPORT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/transport/trips/{id}/depart | TRANSPORT.UPDATE | Works + TODO checks | PLANNED → IN_TRANSIT. Truck leaves. BR-04: transport permit ACTIVE, valid today, loaded m3 and log count within its limits. Set departed_at. |
| POST | /api/v1/transport/trips/{id}/arrive | TRANSPORT.UPDATE | Works + TODO checks | IN_TRANSIT → DELIVERED. Truck arrives. Set arrived_at, then FR-22 reconciles (BR-11). |
| POST | /api/v1/transport/trips/{id}/cancel | TRANSPORT.APPROVE | Works + TODO checks | PLANNED → CANCELLED. Cancel a planned trip. |
| GET | /api/v1/transport/trips/{id}/logs | TRANSPORT.READ | Works | List transport.trip_logs |
| POST | /api/v1/transport/trips/{id}/logs | TRANSPORT.UPDATE | Works + TODO checks | Add a transport.trip_logs row |
| GET | /api/v1/transport/trips/{id}/checkpoints | TRANSPORT.READ | Works | List transport.trip_checkpoints |
| POST | /api/v1/transport/trips/{id}/checkpoints | TRANSPORT.UPDATE | Works + TODO checks | Add a transport.trip_checkpoints row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `transport.trips` | `Trip` | `domain/Trip.java` |
| `transport.trip_logs` | `TripLog` | `domain/TripLog.java` |
| `transport.trip_checkpoints` | `TripCheckpoint` | `domain/TripCheckpoint.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__transport_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-04** a trip needs an ACTIVE transport permit valid on the day, within its m³: `businessrules/br04_transport_permit/TransportPermitRule.java`
- **BR-11** received m³ must be within the tolerance of dispatched m³, otherwise a variance case: `businessrules/br11_transport_tolerance/TransportToleranceRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/TripService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/TripService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/TripService.java` → `depart`: call BR-04 before the status changes. Truck leaves. BR-04: transport permit ACTIVE, valid today, loaded m3 and log count within its limits. Set departed_at.
- [ ] `service/TripService.java` → `arrive`: call BR-11 before the status changes. Truck arrives. Set arrived_at, then FR-22 reconciles (BR-11).
- [ ] `service/TripService.java` → `cancel`: Cancel a planned trip.
- [ ] `service/TripService.java` → `addTripLog`: check the parent status allows new logs.
- [ ] `service/TripService.java` → `addTripCheckpoint`: check the parent status allows new checkpoints.
- [ ] Tests: add `src/test/java/lk/timbertrack/transport/fr20_trips/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-20)` and `NotImplementedYetException`.

## Folder layout

```
fr20_trips/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/transport/fr-20-trips` works against your endpoints.
