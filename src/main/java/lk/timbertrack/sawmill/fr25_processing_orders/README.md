# FR-25 Processing orders — Phase 1

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sawmill/fr25_processing_orders` |
| Frontend | `src/modules/sawmill/fr-25-processing-orders` |
| Branch | `feature/fr-25-processing-orders` |
| Permission area | PRODUCTION |
| Business rule | BR-05: stock cannot go negative |

Phase 1 implements the order header, non-reserving draft workflow, input selection, planned output estimation, audit-preserving removals and draft cancellation. It does not alter inventory or actual production outputs. A successful draft is not a released production order.

## Endpoints

All paths below are relative to `/api/v1/sawmill/processing-orders`.

| Method | Path | Permission | Phase 1 status |
| --- | --- | --- | --- |
| GET | / | READ | List (paging/filter/sort/search) |
| GET | /{id} | READ | Get one order |
| POST | / | CREATE | Create a draft; server generates order number |
| PUT | /{id} | UPDATE | Edit draft header; requires current order version |
| GET | /available-logs/{logId} | READ | Validate received log and available stock; no reservation |
| GET | /{id}/inputs | READ | List non-voided input rows |
| POST | /{id}/inputs | UPDATE | Select log into draft; server resolves volume |
| POST | /{id}/inputs/{inputId}/void | UPDATE | Remove selected input; requires child version |
| GET | /{id}/planned-outputs | READ | List non-voided plans |
| POST | /{id}/planned-outputs | UPDATE | Add planned output; server calculates rectangular volume |
| PUT | /{id}/planned-outputs/{outputId} | UPDATE | Replace planned output details; requires child version |
| POST | /{id}/planned-outputs/{outputId}/void | UPDATE | Remove planned output; requires child version |
| POST | /{id}/cancel | APPROVE | Cancel draft with mandatory reason; released orders blocked |
| POST | /{id}/release | APPROVE | Validates request and stock, then 501 until atomic stock reservation |
| POST | /{id}/start | UPDATE | Checks version/status, then 501 until stock issue |
| POST | /{id}/complete | UPDATE | Checks version/status, then 501 until production posting |

## Draft behaviour

- A draft may contain zero logs. Fields are optional while saving.
- Headers are editable only in DRAFT. A selected mill location must exist, be active and have type MILL.
- Operator IDs refer to auth.users through the existing DB foreign key. Operator eligibility/active-role validation needs the user-access service contract before release.
- `draftStep` is 0 (details), 1 (select logs) or 2 (review).
- A selected log must be RECEIVED in FR-17 with a positive registered volume and exactly one matching stock item. The stock item must be AVAILABLE or LOW_STOCK, have the same on-hand volume and a location. BR-05 is checked against its available volume.
- Draft selections do not reserve stock or set issued_at. Two drafts may select the same log; one draft cannot select it twice. Existing allocated inputs cannot be selected in another order.
- Stock availability at draft selection is advisory; it must be locked and checked again when releasing.
- Planned output volumes are calculated in m³ from lengthM, widthMm, thicknessMm and quantity; lengthM is in metres, other dimensions in millimetres. The grade for rectangular plans is A, B or C; by-products use a named `By-product: ...` and a positive bulk volume. The sum of active plans cannot exceed the selected log volume.
- These are **planned outputs**, not actual timber produced. Actual production and wastage stay in FR-26.
- Removing a draft row marks it voided and creates an audit entry. No DELETE. Cancelling retains the order, selected inputs and plans for history.
- Parent pessimistic locks serialize header updates, action checks and child edits in one order. Header updates/actions use the order version; individual child updates/voids use the child's version. Child mutations do not advance header version.
- Clients must reload the header and active children before editing or submitting, and never infer stock allocation from draft selection.

## Example request bodies

Create (POST /):
```json
{"plannedDate":"2026-12-20","locationId":2,"operatorId":1,"draftStep":0}
```
Use actual mill and operator IDs obtained locally. An empty object is also a valid draft.

Update header (PUT /{id}):
```json
{"version":0,"draftStep":2}
```

Add an existing received, in-stock log (POST /{id}/inputs):
```json
{"logId":1}
```

Plan a timber output (POST /{id}/planned-outputs):
```json
{"product":"Planks","grade":"A","lengthM":2.4,"widthMm":150,"thicknessMm":25,"quantity":20}
```

The calculated volume is 0.180 m³. PUT on an existing plan takes full output details plus that row's version.

Void child (POST /{id}/inputs/{inputId}/void or /{id}/planned-outputs/{outputId}/void):
```json
{"version":0}
```

Cancel draft (POST /{id}/cancel):
```json
{"version":1,"reason":"Processing plan changed"}
```

Use the current version from the specific row response. All protected requests use the session; POST and PUT require the project's CSRF handling. Use a new Idempotency-Key UUID for each distinct POST.

## Migration

The new FR-25 migration adds voided/allocated flags to processing_inputs; voided, grade and dimensions to planned_outputs; permits millimetre-level length; adds the missing input-log foreign key for new writes; and checks draft_step and cancellation reason. Existing header columns from the SRS alignment migration are mapped in Java. The original global unique constraint becomes two partial unique indexes (active input per order/log; allocated input per log). Existing active non-draft orders are conservatively marked allocated during migration; this describes FR-25 local claims only, not physical inventory reservations. Review legacy demo records with the team before deployment. No old migration is modified and no row is deleted.

## Integration still required

The supplied FR-24, FR-29, FR-31 and FR-26 sources do not provide the finished transactional stock operations. Before Phase 2:
- FR-24 confirm must create actual inventory receipt stock and set FR-17 log to RECEIVED.
- FR-29/FR-31 must offer a public service method to atomically reserve all selected whole logs under row locks, check BR-05, and account for quantities/reservation records and movements according to the owner's contract. Release must use this method in the same transaction, set each selected input allocated=true, and then transition DRAFT to NOT_STARTED. A local allocated flag alone is not enough.
- FR-31 stock issue at start must atomically consume/issue reserved logs and set the issuance metadata; agree the corresponding FR-17 status change.
- Cancelling any previously released order must release its physical reservations atomically and clear local allocated claims. Do not release claims for completed/consumed logs.
- FR-26 must own actual output and wastage posting under BR-14. Complete must rely on the agreed FR-26 posting state and must not post the same stock twice.
- The frontend's current Record output workflow represents actual outputs, so it must call FR-26 rather than use planned_outputs as finished inventory. Map numeric IDs, uppercase statuses and API versions separately.

No changes to the dependency packages have been made. Do not enable the blocked transitions by merely removing the 501 exceptions.

## Tests

```powershell
.\mvnw.cmd "-Dtest=PlannedOutputVolumeTest" test
.\mvnw.cmd "-Dtest=ProcessingOrderApiTest" test
.\mvnw.cmd verify
```

API tests use the team's embedded PostgreSQL configuration; fixture logs and stocks are inserted into the isolated test database, not local/production data. These tests cover draft lifecycle, shared draft selection, BR-05 rejection, output volume, soft voids, stale versions, permission gating and dependency-blocked transitions.

The full Maven build/test suite must still pass in the actual backend checkout. Only the standalone Java volume smoke checks were run while preparing these files.
