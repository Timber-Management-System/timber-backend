# FR-18 Equipment, labour and safety

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/felling/fr18_equipment_safety` |
| Java package | `lk.timbertrack.felling.fr18_equipment_safety` |
| Frontend folder | `src/modules/felling/fr-18-equipment-safety` in timber-frontend |
| Branch | `feature/fr-18-equipment-safety` |
| Owner (week plan) | D09 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/felling/equipment-usage | TREES_FELLING.READ | Works | List felling.equipment_usage (paging, filters, sort, q) |
| GET | /api/v1/felling/equipment-usage/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/equipment-usage | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/equipment-usage/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/felling/labour-records | TREES_FELLING.READ | Works | List felling.labour_records (paging, filters, sort, q) |
| GET | /api/v1/felling/labour-records/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/labour-records | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/labour-records/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/felling/safety-incidents | TREES_FELLING.READ | Works | List felling.safety_incidents (paging, filters, sort, q) |
| GET | /api/v1/felling/safety-incidents/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/safety-incidents | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/safety-incidents/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/felling/safety-incidents/{id}/investigate | TREES_FELLING.UPDATE | Works + TODO checks | REPORTED → UNDER_INVESTIGATION. Start the investigation. |
| POST | /api/v1/felling/safety-incidents/{id}/require-action | TREES_FELLING.UPDATE | Works + TODO checks | UNDER_INVESTIGATION → ACTION_REQUIRED. Corrective action is needed. |
| POST | /api/v1/felling/safety-incidents/{id}/resolve | TREES_FELLING.APPROVE | Works + TODO checks | UNDER_INVESTIGATION/ACTION_REQUIRED → RESOLVED. Mark resolved. |
| POST | /api/v1/felling/safety-incidents/{id}/close | TREES_FELLING.APPROVE | Works + TODO checks | RESOLVED → CLOSED. Close the incident. |
| GET | /api/v1/felling/safety-incidents/{id}/events | TREES_FELLING.READ | Works | List felling.safety_incident_events |
| POST | /api/v1/felling/safety-incidents/{id}/events | TREES_FELLING.UPDATE | Works + TODO checks | Add a felling.safety_incident_events row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `felling.equipment_usage` | `EquipmentUsage` | `domain/EquipmentUsage.java` |
| `felling.labour_records` | `LabourRecord` | `domain/LabourRecord.java` |
| `felling.safety_incidents` | `SafetyIncident` | `domain/SafetyIncident.java` |
| `felling.safety_incident_events` | `SafetyIncidentEvent` | `domain/SafetyIncidentEvent.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__felling_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-10** field data must be entered within the allowed number of days: `businessrules/br10_entry_deadline/EntryDeadlineRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/EquipmentUsageService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/EquipmentUsageService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/LabourRecordService.java` → `beforeCreate`: On create: BR-10 EntryDeadlineRule on work_date.
- [ ] `service/LabourRecordService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/SafetyIncidentService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/SafetyIncidentService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/SafetyIncidentService.java` → `investigate`: Start the investigation.
- [ ] `service/SafetyIncidentService.java` → `require-action`: Corrective action is needed.
- [ ] `service/SafetyIncidentService.java` → `resolve`: Mark resolved.
- [ ] `service/SafetyIncidentService.java` → `close`: Close the incident.
- [ ] `service/SafetyIncidentService.java` → `addSafetyIncidentEvent`: check the parent status allows new events.
- [ ] Tests: add `src/test/java/lk/timbertrack/felling/fr18_equipment_safety/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-18)` and `NotImplementedYetException`.

## Folder layout

```
fr18_equipment_safety/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/felling/fr-18-equipment-safety` works against your endpoints.
