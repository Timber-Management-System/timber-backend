# FR-06 Quota tracking

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr06_quota_tracking` |
| Java package | `lk.timbertrack.licence.fr06_quota_tracking` |
| Frontend folder | `src/modules/licence-permit/fr-06-quota-tracking` in timber-frontend |
| Branch | `feature/fr-06-quota-tracking` |
| Owner (week plan) | D04 |
| Permission area | `LICENCES_PERMITS` (read), `TREES_FELLING` (record) |

Contract: the frontend's `docs/api/fr-06-fr-07-proposed-contract.md`; reference implementation `utils/quota-server.ts`.

## Endpoints

| Method | Path | Action | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/licence-permit/quota/permits | LICENCES_PERMITS R | ACTIVE, SUSPENDED and EXPIRED permits: allocatedM3, usedM3, remainingM3, version, split per species |
| GET | /api/v1/licence-permit/quota/permits/{id} | LICENCES_PERMITS R | One permit's quota |
| GET | /api/v1/licence-permit/quota/permits/{id}/felling-entries | LICENCES_PERMITS R | Its entries, APPROVED and BLOCKED, newest first |
| GET | /api/v1/licence-permit/quota/felling-entries | LICENCES_PERMITS R | All entries; `status=BLOCKED` for the blocked attempts (FR-06.4), `permitId` optional |
| POST | /api/v1/licence-permit/quota/felling-entries | TREES_FELLING C | Record felling; `Idempotency-Key` makes a double submit save once. 201 `{ entry, permit }` |

## Recording felling

One transaction with the permit row locked (`FOR NO KEY UPDATE`), in the order of the reference implementation:

| Step | Refused with |
| --- | --- |
| Permit exists | 422 INVALID_INPUT |
| Permit is ACTIVE | 422 PERMIT_NOT_ACTIVE |
| Species is on the permit, log count ≥ 1, volume > 0 | 422 INVALID_INPUT |
| Felling date not in the future and not before the permit's first day | 422 INVALID_INPUT |
| Permit and company licence valid on the felling date (BR-06) | 422 DOCUMENT_EXPIRED |
| `expectedPermitVersion` is the permit's current version | 409 QUOTA_CHANGED, `details.availableM3` |
| Volume fits the permit's and the species' remaining quota (BR-01, `PermitQuotaRule`) | 422 QUOTA_EXCEEDED or QUOTA_EXHAUSTED, `details.availableM3`, `details.requestedM3` |

A refused quota attempt is saved as a BLOCKED entry in a separate transaction (so it survives the refusal), audited as
`BLOCK` and sent to the bell as `felling-blocked`. A BLOCKED entry never counts as used.

On success: the entry gets a `FEL-yyyy-nnnnnn` reference and the quota left after it, the species' `used_m3` grows,
the permit's version goes up, and the audit log gets `CREATE`. When felling first reaches 80 % of the quota a
`quota-used` notification is sent.

`usedM3` is the sum of APPROVED entries. Entries are never edited or deleted (BR-09); a correction is a quota amendment (FR-05).

## Tables

| Table | Entity | File |
| --- | --- | --- |
| `licence.felling_entries` | `FellingEntry` | `domain/FellingEntry.java` |

`licence.permit_species_quotas.used_m3` (owned by FR-05) is kept in step here; its CHECK `used_m3 <= quota_m3` is the backstop.

## Business rules

- **BR-01** permit quota: `businessrules/br01_permit_quota/PermitQuotaRule.java`
- **BR-06** expired licences and permits block new work
- **BR-09** no delete, adjust only
