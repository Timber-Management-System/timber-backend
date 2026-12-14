# FR-21 Delivery notes

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/transport/fr21_delivery_notes` |
| Java package | `lk.timbertrack.transport.fr21_delivery_notes` |
| Frontend folder | `src/modules/transport/fr-21-delivery-notes` in timber-frontend |
| Branch | `feature/fr-21-delivery-notes` |
| Owner (week plan) | D11 |
| Permission area | `TRANSPORT` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/transport/delivery-notes | TRANSPORT.READ | Works | List transport.delivery_notes (paging, filters, sort, q) |
| GET | /api/v1/transport/delivery-notes/{id} | TRANSPORT.READ | Works | Get one row |
| POST | /api/v1/transport/delivery-notes | TRANSPORT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/transport/delivery-notes/{id} | TRANSPORT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/transport/delivery-notes/{id}/pdf | TRANSPORT.READ | 501 TODO | Printable delivery note (PDF, OpenPDF). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `transport.delivery_notes` | `DeliveryNote` | `domain/DeliveryNote.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__transport_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-11** received m³ must be within the tolerance of dispatched m³, otherwise a variance case: `businessrules/br11_transport_tolerance/TransportToleranceRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/DeliveryNoteService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/DeliveryNoteService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/DeliveryNotesExtrasService.java` → `pdf` (now 501): Printable delivery note (PDF, OpenPDF). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/transport/fr21_delivery_notes/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-21)` and `NotImplementedYetException`.

## Folder layout

```
fr21_delivery_notes/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/transport/fr-21-delivery-notes` works against your endpoints.
