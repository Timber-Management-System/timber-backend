# FR-10 Site and lot

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr10_site_lot` |
| Java package | `lk.timbertrack.site.fr10_site_lot` |
| Frontend folder | `src/modules/site-tree/fr-10-site-lot` in timber-frontend |
| Branch | `feature/fr-10-site-lot` |
| Permission area | `TREES_FELLING` |
| Screens | S-03.1 Sites & lots, S-03.2 Register site / lot, S-03.8 Site / lot detail |

## What it does

The register works per **lot** (one row = one lot of a site), the way the S-03.1 screen shows it.

- Registering a lot with a site name that does not exist yet creates the site (`site_code` = `SITE-yyyy-nnnnnn`).
  Site names are unique, case ignored.
- All lots of a site are in one district. The district can change while the lot is the site's only lot.
- Owner, ownership (STATE, PRIVATE, LEASED), GN division, access notes and the GPS point are kept per lot.
- The site's area is the total of its open lots.
- `permit` = a felling permit number (FR-05). The lot is added to that permit's lot list. Only DRAFT, PENDING or
  ACTIVE permits, and only a permit on the same site (a permit without a site takes the lot's site).
  Removing a lot from a permit is done on the permit (FR-05 edit), not here (`PERMIT_LINKED`).
- A lot that has trees or is on a permit can't move to another site.
- No delete (BR-09). A lot is **closed** with a reason (10+ characters). When the last open lot closes, the site
  is closed too, and no new lots can be added to it.

Lot status is worked out on every read, so it is never out of date:

| Status | When |
| --- | --- |
| `CLOSED` | the lot was closed |
| `QUOTA_USED` | the lot's current permit has approved felling (FR-06) up to its volume quota |
| `SURVEY_PENDING` | no tree surveyed on the lot yet (FR-11; rejected trees don't count) |
| `ACTIVE` | otherwise |

The lot's current permit is its newest permit still in use (ACTIVE, SUSPENDED, PENDING, DRAFT), else its newest
permit. Rejected permits are ignored.

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/site-tree/site-lots | TREES_FELLING.READ | Paged list. `q` (site, lot, owner, district, site code), `district`, `ownershipType`, `permit`, `status` |
| GET | /api/v1/site-tree/site-lots/form-options | TREES_FELLING.READ | The 25 districts and the permits a lot can be linked to |
| GET | /api/v1/site-tree/site-lots/{id} | TREES_FELLING.READ | One lot |
| POST | /api/v1/site-tree/site-lots | TREES_FELLING.CREATE | Register a lot |
| PUT | /api/v1/site-tree/site-lots/{id} | TREES_FELLING.UPDATE | Edit a lot; send `version` to get `VERSION_CONFLICT` when someone saved first |
| POST | /api/v1/site-tree/site-lots/{id}/close | TREES_FELLING.APPROVE | Close a lot: `{ "reason": "...", "version": n }` |

## Errors

| Code | HTTP | When |
| --- | --- | --- |
| `DUPLICATE_LOT` | 409 | the lot number is already on that site |
| `SITE_DISTRICT_MISMATCH` | 422 | the site has other lots in another district (`details.siteDistrict`) |
| `UNKNOWN_DISTRICT` | 422 | not one of the 25 districts |
| `PERMIT_NOT_LINKABLE` | 422 | the permit does not exist or is not DRAFT, PENDING or ACTIVE |
| `PERMIT_OTHER_SITE` | 422 | the permit covers another site |
| `PERMIT_LINKED` | 409 | the edit clears the permit of a lot that is on one |
| `NOT_EDITABLE` | 409 | closed lot or site, or moving a lot that has trees or a permit |
| `REASON_REQUIRED` | 422 | close reason shorter than 10 characters |
| `VERSION_CONFLICT` | 409 | someone saved the lot first |

## For other modules

`SiteLotService.lotRef(id)` and `SiteLotService.findLot(siteName, lotNo)` return a `LotRef` (id, lot number,
site id, site name, status) for FR-11 tree survey, FR-14 replanting, FR-15 work orders and FR-16 felled trees.

## Tables

| Table | Columns added by `V2026_12_15_1700__fr10_site_lot_fields.sql` |
| --- | --- |
| `site.sites` | unique lower(name), ownership check |
| `site.lots` | gn_division, owner, ownership, access_notes, latitude, longitude, closed_reason, closed_at, closed_by; status OPEN / CLOSED |

## Tests

`src/test/java/lk/timbertrack/site/fr10_site_lot/SiteLotIntegrationTest.java`: register, duplicate lot, district
checks, permit linking (same site, other site, unknown permit), version conflict, derived status from trees,
filters, close (permission, reason, site closes with its last lot) and the audit log.
