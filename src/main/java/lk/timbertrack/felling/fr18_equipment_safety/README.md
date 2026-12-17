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
| POST | /api/v1/felling/equipment-usage/{id}/submit | TREES_FELLING.UPDATE | Works | DRAFT → SUBMITTED. Send the equipment record for approval. |
| POST | /api/v1/felling/equipment-usage/{id}/approve | TREES_FELLING.APPROVE | Works | SUBMITTED → APPROVED (locked). BR-07. |
| POST | /api/v1/felling/equipment-usage/{id}/return | TREES_FELLING.APPROVE | Works | SUBMITTED → DRAFT with a note (reason). BR-07. |
| POST | /api/v1/felling/equipment-usage/{id}/void | TREES_FELLING.UPDATE | Works | DRAFT / SUBMITTED → VOID with a reason (BR-09). |
| GET | /api/v1/felling/labour-records | TREES_FELLING.READ | Works | List felling.labour_records (paging, filters, sort, q) |
| GET | /api/v1/felling/labour-records/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/labour-records | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/labour-records/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/felling/labour-records/{id}/submit | TREES_FELLING.UPDATE | Works | DRAFT → SUBMITTED. Send the labour record for approval. |
| POST | /api/v1/felling/labour-records/{id}/approve | TREES_FELLING.APPROVE | Works | SUBMITTED → APPROVED (locked). BR-07. |
| POST | /api/v1/felling/labour-records/{id}/return | TREES_FELLING.APPROVE | Works | SUBMITTED → DRAFT with a note (reason). BR-07. |
| POST | /api/v1/felling/labour-records/{id}/void | TREES_FELLING.UPDATE | Works | DRAFT / SUBMITTED → VOID with a reason (BR-09). |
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

- [x] `service/EquipmentUsageService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [x] `service/EquipmentUsageService.java` → `beforeUpdate`: block changes the current status does not allow.
- [x] `service/LabourRecordService.java` → `beforeCreate`: On create: BR-10 EntryDeadlineRule on work_date.
- [x] `service/LabourRecordService.java` → `beforeUpdate`: block changes the current status does not allow.
- [x] `service/SafetyIncidentService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [x] `service/SafetyIncidentService.java` → `beforeUpdate`: block changes the current status does not allow.
- [x] `service/SafetyIncidentService.java` → `investigate`: Start the investigation.
- [x] `service/SafetyIncidentService.java` → `require-action`: Corrective action is needed.
- [x] `service/SafetyIncidentService.java` → `resolve`: Mark resolved.
- [x] `service/SafetyIncidentService.java` → `close`: Close the incident.
- [x] `service/SafetyIncidentService.java` → `addSafetyIncidentEvent`: check the parent status allows new events.
- [x] Tests: add `src/test/java/lk/timbertrack/felling/fr18_equipment_safety/` tests for every endpoint you finish (see docs/08-testing.md).

## Rules as built

Labour records and equipment usage follow an approval workflow (BR-09: never deleted):

```
DRAFT -> SUBMITTED -> APPROVED (locked)
SUBMITTED -> DRAFT          returned for correction, with a note
DRAFT | SUBMITTED -> VOID   with a reason
```

`submit: true` on create or update sends a draft in the same call. Every record also carries `names` (work order number,
site, and the people who recorded, last changed, approved or voided it) for the page.

| Where | Check | Error |
| --- | --- | --- |
| Equipment create | `equipmentCode` (or the older free-text `equipment`) is required | 400 `VALIDATION_FAILED` |
| Labour create | A worker: `workerId`, `workerCode` (employee number) or, for a casual worker, `workerName` | 400 `VALIDATION_FAILED` / 422 `UNKNOWN_WORKER` |
| Labour / equipment create and update | `startTime` + `endTime` give the hours (same day, rounded to 0.25 h; the end after the start). Without them `hours` is required. ABSENT / LEAVE record 0 hours | 400 `VALIDATION_FAILED` (`details.field`) |
| Labour / equipment update | Only while DRAFT or SUBMITTED | 409 `INVALID_STATUS` |
| Approve, return | BR-07: not the person who entered the record, nor who last changed its details (`editedBy`) | 403 `SELF_APPROVAL_NOT_ALLOWED` |
| Return, void | A `reason` is required | 400 `VALIDATION_FAILED` |
| Incident close | BR-07: not the person who reported it | 403 `SELF_APPROVAL_NOT_ALLOWED` |

Incidents also keep `location`, `peopleInvolved`, `equipmentInvolved` and `immediateAction`, and every response carries the
`history` (all events with names), the `correctiveAction` (latest REQUIRE_ACTION note) and the `resolution` (latest RESOLVE note).
The new columns are in `V2026_12_17_1400__fr18_fr19_page_fields.sql`.


| Where | Check | Error |
| --- | --- | --- |
| Labour / equipment create | `workOrderId`, the date and `hours` are required (labour also `workerId`, equipment also `equipment`) | 400 `VALIDATION_FAILED` |
| Labour / equipment create and update | The work order exists | 422 `UNKNOWN_WORK_ORDER` |
| Labour / equipment create and update | The work order is `PLANNED` or `IN_PROGRESS`; a completed or cancelled order locks its records | 409 `WORK_ORDER_CLOSED` |
| Labour / equipment create, and update when the date changes | BR-10: `workDate` / `usedOn` not in the future and within `entry.deadlineDays` (FR-58 setting, default 3) | 422 `ENTRY_DEADLINE_PASSED` |
| Labour / equipment create and update | At most 24 hours in a day (labour: `hours` + `overtimeHours`) | 422 `INVALID_INPUT` (`details.field`) |
| Incident create | `occurredAt` (not in the future), `type`, `severity`, `description` are required; `injuredCount` defaults to 0 | 400 `VALIDATION_FAILED` |
| Incident create and update | `workOrderId`, when given, exists (any status: BR-10 does not apply, a late safety report is never refused) | 422 `UNKNOWN_WORK_ORDER` |
| Incident update | Not when `RESOLVED` or `CLOSED` | 409 `INVALID_STATUS` |
| `require-action`, `resolve` | A `reason` is required (the corrective action / how it was resolved) | 400 `VALIDATION_FAILED` |
| Add event | `note` is required; a `CLOSED` incident takes no new events | 400 / 409 `INVALID_STATUS` |

Every status change (and the first report) writes a `felling.safety_incident_events` row with the action
(`REPORTED`, `INVESTIGATE`, `REQUIRE_ACTION`, `RESOLVE`, `CLOSE`), the reason as the note, the user and the time,
so `GET /safety-incidents/{id}/events` is the incident's full history.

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
