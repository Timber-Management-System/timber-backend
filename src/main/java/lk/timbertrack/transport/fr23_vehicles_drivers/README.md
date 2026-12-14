# FR-23 Vehicles and drivers

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/transport/fr23_vehicles_drivers` |
| Java package | `lk.timbertrack.transport.fr23_vehicles_drivers` |
| Frontend folder | `src/modules/transport/fr-23-vehicles-drivers` in timber-frontend |
| Branch | `feature/fr-23-vehicles-drivers` |
| Owner (week plan) | D12 |
| Permission area | `TRANSPORT` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/transport/vehicles-drivers/vehicles | TRANSPORT.READ | Works | List transport.vehicles (paging, filters, sort, q) |
| GET | /api/v1/transport/vehicles-drivers/vehicles/{id} | TRANSPORT.READ | Works | Get one row |
| POST | /api/v1/transport/vehicles-drivers/vehicles | TRANSPORT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/transport/vehicles-drivers/vehicles/{id} | TRANSPORT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/transport/vehicles-drivers/drivers | TRANSPORT.READ | Works | List transport.drivers (paging, filters, sort, q) |
| GET | /api/v1/transport/vehicles-drivers/drivers/{id} | TRANSPORT.READ | Works | Get one row |
| POST | /api/v1/transport/vehicles-drivers/drivers | TRANSPORT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/transport/vehicles-drivers/drivers/{id} | TRANSPORT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/transport/vehicles-drivers/fuel-logs | TRANSPORT.READ | Works | List transport.fuel_logs (paging, filters, sort, q) |
| GET | /api/v1/transport/vehicles-drivers/fuel-logs/{id} | TRANSPORT.READ | Works | Get one row |
| POST | /api/v1/transport/vehicles-drivers/fuel-logs | TRANSPORT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/transport/vehicles-drivers/fuel-logs/{id} | TRANSPORT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/transport/vehicles-drivers/maintenance-logs | TRANSPORT.READ | Works | List transport.maintenance_logs (paging, filters, sort, q) |
| GET | /api/v1/transport/vehicles-drivers/maintenance-logs/{id} | TRANSPORT.READ | Works | Get one row |
| POST | /api/v1/transport/vehicles-drivers/maintenance-logs | TRANSPORT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/transport/vehicles-drivers/maintenance-logs/{id} | TRANSPORT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `transport.vehicles` | `Vehicle` | `domain/Vehicle.java` |
| `transport.drivers` | `Driver` | `domain/Driver.java` |
| `transport.fuel_logs` | `FuelLog` | `domain/FuelLog.java` |
| `transport.maintenance_logs` | `MaintenanceLog` | `domain/MaintenanceLog.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__transport_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/VehicleService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/VehicleService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/DriverService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/DriverService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/FuelLogService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/FuelLogService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/MaintenanceLogService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/MaintenanceLogService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] Tests: add `src/test/java/lk/timbertrack/transport/fr23_vehicles_drivers/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-23)` and `NotImplementedYetException`.

## Folder layout

```
fr23_vehicles_drivers/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/transport/fr-23-vehicles-drivers` works against your endpoints.
