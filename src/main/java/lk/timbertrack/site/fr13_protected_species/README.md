# FR-13 Protected species

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr13_protected_species` |
| Java package | `lk.timbertrack.site.fr13_protected_species` |
| Frontend folder | `src/modules/site-tree/fr-13-protected-species` in timber-frontend |
| Branch | `feature/fr-13-protected-species` |
| Permission area | `TREES_FELLING` (READ to see, APPROVE to change) |
| Screen | S-03.5 Protected species |

## What it does

The list BR-02 reads. Each entry points to a species in master data (FR-57) and has a status:

| Status | Meaning |
| --- | --- |
| `PROTECTED` | can never be felled. Its trees are `PROTECTED` and can't be approved (FR-12) without an approval reference |
| `RESTRICTED` | can be felled only under a permit that names it (FR-12 checks the permit's species) |
| `DELISTED` | off the list (never deleted, BR-09) |

- Adding needs the species to exist in master data (`UNKNOWN_SPECIES`); a species is on the list once (`DUPLICATE`).
- Every edit needs a reason of 10+ characters (BR-09) and is kept in the history (who, when, why, status from / to).
- The list keeps the master data flag `admin.species.is_protected` in step (that is what the FR-11 survey reads), through
  `SpeciesService.setProtected`.
- Becoming `PROTECTED`: the species' pending and approved (not felled) trees become `PROTECTED`.
  Leaving `PROTECTED`: its protected trees go back to the approval queue (`PENDING_APPROVAL`).
  Each tree moved is an event on the species (`TREE_FLAGGED`, `TREE_RELEASED`) and in the tree's audit log.
- Changing the list is legal data, so it needs TREES_FELLING approve (supervisors, managers), not field teams.

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/site-tree/protected-species | TREES_FELLING.READ | Paged list, A to Z. `q`, `status` |
| GET | /api/v1/site-tree/protected-species/{id} | TREES_FELLING.READ | One entry with history |
| POST | /api/v1/site-tree/protected-species | TREES_FELLING.APPROVE | `{ name, scientificName, status, authority, reference }` |
| PUT | /api/v1/site-tree/protected-species/{id} | TREES_FELLING.APPROVE | same + `reason` (10+), `version` |

## Errors

| Code | HTTP | When |
| --- | --- | --- |
| `UNKNOWN_SPECIES` | 422 | not in master data |
| `DUPLICATE` | 409 | already on the list |
| `REASON_REQUIRED` | 422 | edit without a 10+ character reason |
| `VERSION_CONFLICT` | 409 | someone saved first |

## For other modules

`ProtectedSpeciesService.isProtected(speciesId)`.

## Tables

`site.protected_species` (+ `scientific_name`, active kept in step with status) and `site.protected_species_events`
(+ `note`, `from_status`, `to_status`): `V2026_12_15_2000__fr13_protected_species_fields.sql`.

## Tests

`src/test/java/lk/timbertrack/site/fr13_protected_species/ProtectedSpeciesIntegrationTest.java`: permission, add,
duplicate, unknown species, reason, protect (trees flagged, master flag set, new survey is PROTECTED), version conflict,
delist (trees released), events and filters.
