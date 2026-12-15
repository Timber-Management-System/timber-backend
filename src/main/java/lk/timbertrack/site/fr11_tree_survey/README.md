# FR-11 Tree survey

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr11_tree_survey` |
| Java package | `lk.timbertrack.site.fr11_tree_survey` |
| Frontend folder | `src/modules/site-tree/fr-11-tree-survey` in timber-frontend |
| Branch | `feature/fr-11-tree-survey` |
| Permission area | `TREES_FELLING` |
| Screen | S-03.3 Tree survey |

## What it does

- A surveyed tree gets a tag `TREE-yyyy-nnnnnn`, its FR-10 lot, species (FR-57 master data, by code or name in any
  language), girth (cm), height (m), GPS point, photo and notes. The surveyor and date are set by the system.
- **BR-02**: a protected species is saved as `PROTECTED`; every other tree as `PENDING_APPROVAL` for FR-12.
- **BR-13**: the standing volume is estimated as basal area (from the girth) x height x form factor 0.5, rounded with
  the approved rounding scale (`admin.volume_settings`). Log volumes later use the approved formula (FR-17).
- A closed lot (FR-10) takes no more trees.
- Pending, rejected and protected trees can be corrected (`PUT`); a rejected tree goes back for approval. Approved and
  felled trees belong to FR-12 / FR-16 and are not edited here.
- No delete (BR-09).
- CSV import saves all rows or none: every bad row is listed in `details.errors` (`row`, `message`).

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/site-tree/trees | TREES_FELLING.READ | Paged list. `q` (tag, species, site, lot), `siteLotId`, `species`, `status`, `surveyedBy` (name) |
| GET | /api/v1/site-tree/trees/form-options | TREES_FELLING.READ | Active species with the protected flag, open lots, form factor and rounding |
| GET | /api/v1/site-tree/trees/{id} | TREES_FELLING.READ | One tree |
| POST | /api/v1/site-tree/trees | TREES_FELLING.CREATE | Record a tree |
| PUT | /api/v1/site-tree/trees/{id} | TREES_FELLING.UPDATE | Correct a tree (send `version`) |
| POST | /api/v1/site-tree/trees/{id}/photo | TREES_FELLING.UPDATE | Upload the photo (multipart `file`, PNG / JPEG / WEBP) |
| GET | /api/v1/site-tree/trees/{id}/photo | TREES_FELLING.READ | Download the photo |
| POST | /api/v1/site-tree/trees/import | TREES_FELLING.CREATE | Import a CSV (multipart `file`): site, lot, species, girth_cm, height_m, latitude, longitude, notes, photo |

## Errors

| Code | HTTP | When |
| --- | --- | --- |
| `UNKNOWN_LOT` | 422 | the lot does not exist |
| `LOT_CLOSED` | 409 | the lot is closed |
| `UNKNOWN_SPECIES` | 422 | not an active species |
| `NOT_EDITABLE` | 409 | the tree is approved or felled |
| `STATUS_CHANGE_NOT_ALLOWED` | 409 | another module asked for a status change the current status does not allow |
| `IMPORT_FAILED` | 422 | CSV rows are wrong (`details.errors`); nothing saved |
| `VERSION_CONFLICT` | 409 | someone saved the tree first |

## For other modules

- `TreeSurveyService.ref(id)` returns a `TreeRef` (tag, lot, species, protected flag, status, volume).
- `TreeSurveyService.changeStatus(id, fromStatuses, toStatus, auditAction, details)` is how FR-12 (approve / reject),
  FR-13 and FR-16 (felled, and back when a felling record is voided) move a tree. The caller checks its own rules
  (BR-02, BR-07) first; this checks the move is allowed from the current status and writes the audit entry.

## Tables

`site.trees`, plus `notes`, `photo_name`, `photo_file_id` and range checks from
`V2026_12_15_1800__fr11_tree_survey_fields.sql`.

## Tests

`src/test/java/lk/timbertrack/site/fr11_tree_survey/TreeSurveyIntegrationTest.java`: record, BR-02 protected status,
volume estimate, unknown species / lot, corrections and version conflict, no edit after approval, photo upload and
download, filters, closed lot, and CSV import (all-or-nothing, quoted cells, row errors).
