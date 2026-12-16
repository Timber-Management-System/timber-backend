# FR-14 Replanting

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr14_replanting` |
| Java package | `lk.timbertrack.site.fr14_replanting` |
| Frontend folder | `src/modules/site-tree/fr-14-replanting` in timber-frontend |
| Branch | `feature/fr-14-replanting` |
| Permission area | `TREES_FELLING` |
| Screen | S-03.6 Replanting |

## What it does

One record per planting job on a lot (`RP-yyyy-nnnnnn`): planting date, lot (FR-10, closed lots too: planting
follows felling), species (FR-57), seedlings, team (FR-15 `felling.teams`, by team code), supervisor, notes, status
`PLANNED` / `IN_PROGRESS` / `COMPLETED` / `CANCELLED`, and the survival check (alive count, check date, survival %).

Rules (the same as the form, `schemas/replanting.schema.ts` in the frontend):

- A new planned job can't be in the past; started or completed work can't be in the future.
- 1 to 10,000 seedlings.
- Survival only for a completed job, never more than planted, with a check date that is not in the future and not
  before planting.
- The supervisor is an active user whose role may update felling work (not ADMIN). An existing record keeps its
  supervisor even if that person has since left.
- Every edit needs a reason (10+ characters, BR-09). Nothing is deleted: a job that will not happen is cancelled
  with a reason; a completed job can't be cancelled; a cancelled job can't be changed.
- Every change is an event (`site.replanting_events`) and in the audit log.

Teams are read by SQL from `felling.teams`, so the site module does not depend on the felling module (FR-15 uses
FR-10, and module cycles are not allowed).

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/site-tree/replanting | TREES_FELLING.READ | Paged, newest planting first. `q`, `status`, `siteLotId`, `from`, `to` |
| GET | /api/v1/site-tree/replanting/form-options | TREES_FELLING.READ | Lots, active teams, species, supervisors |
| GET | /api/v1/site-tree/replanting/{id} | TREES_FELLING.READ | One job with history |
| POST | /api/v1/site-tree/replanting | TREES_FELLING.CREATE | Record a job |
| PUT | /api/v1/site-tree/replanting/{id} | TREES_FELLING.UPDATE | Change a job (`reason`, `version`) |
| POST | /api/v1/site-tree/replanting/{id}/cancel | TREES_FELLING.UPDATE | `{ "reason": "..." }` |

## Errors

| Code | HTTP | When |
| --- | --- | --- |
| `INVALID_INPUT` | 422 | dates or counts that don't fit (`details.field`) |
| `UNKNOWN_LOT`, `UNKNOWN_SPECIES`, `UNKNOWN_TEAM`, `UNKNOWN_SUPERVISOR` | 422 | `details.field` |
| `REASON_REQUIRED` | 422 | edit or cancel without a 10+ character reason |
| `CANCELLED` | 409 | the job is cancelled |
| `COMPLETED` | 409 | cancelling a completed job |
| `VERSION_CONFLICT` | 409 | someone saved first |

## Tables

`site.replanting_records` (+ record_no, team_id, supervisor, status, surviving_count, cancel_reason and checks) and the
new `site.replanting_events`: `V2026_12_15_2100__fr14_replanting_fields.sql`.

## Tests

`src/test/java/lk/timbertrack/site/fr14_replanting/ReplantingIntegrationTest.java`: form options, date rules, team,
survival rules, reason, completion with survival %, version conflict, cancel rules, filters, field team can record.
