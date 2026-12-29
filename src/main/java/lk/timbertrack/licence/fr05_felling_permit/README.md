# FR-05 Felling permit

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr05_felling_permit` |
| Java package | `lk.timbertrack.licence.fr05_felling_permit` |
| Frontend folder | `src/modules/licence-permit/fr-05-felling-permit` in timber-frontend |
| Branch | `feature/fr-05-felling-permit` |
| Owner (week plan) | D03 |
| Permission area | `LICENCES_PERMITS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

Screens S-02.1 (register), S-02.3 (new permit), S-18.3 (amend quota); sequence diagram B "Record felling permit". No delete (BR-09).

| Method | Path | Action | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/licence-permit/felling-permits | READ | Paged register; q = permit, licence or site; status = a stored status or `expiring` |
| GET | /api/v1/licence-permit/felling-permits/summary | READ | Total, active, pending, expiring within 30 days, suspended, expired |
| GET | /api/v1/licence-permit/felling-permits/form-options | READ | Licences valid today (FR-04), authorities, sites with lots (FR-10), species and protected species (FR-57), volume method (BR-13) |
| GET | /api/v1/licence-permit/felling-permits/{id} | READ | One permit with its species split, lots and amendments |
| POST | /api/v1/licence-permit/felling-permits | CREATE | `draft: true` saves a DRAFT; otherwise checks and sends for approval (PENDING) |
| PUT | /api/v1/licence-permit/felling-permits/{id} | UPDATE | Edit a DRAFT or PENDING permit; 409 NOT_EDITABLE after a decision |
| POST | /api/v1/licence-permit/felling-permits/{id}/approve | APPROVE | PENDING → ACTIVE; BR-07 (403 SELF_APPROVAL_NOT_ALLOWED); the licence is checked again |
| POST | /api/v1/licence-permit/felling-permits/{id}/reject | APPROVE | PENDING → REJECTED with a reason |
| POST | /api/v1/licence-permit/felling-permits/{id}/suspend | APPROVE | ACTIVE → SUSPENDED with a reason; notifies "felling-blocked" |
| POST | /api/v1/licence-permit/felling-permits/{id}/reinstate | APPROVE | SUSPENDED → ACTIVE with a reason |
| POST | /api/v1/licence-permit/felling-permits/{id}/amendments | UPDATE | New total quota; never below the felled volume |

The permit refers to the licence, site, lots and species by number or name, as the screens do.

### Checks when a permit is sent (not for a draft)

| Check | Error |
| --- | --- |
| Permit number unique (stored in capitals) | 409 DUPLICATE_PERMIT_NO (drafts too) |
| Licence registered, ACTIVE and not expired today (BR-06) | 422 LICENCE_EXPIRED |
| Licence valid through the permit's last day (BR-06) | 422 LICENCE_ENDS_BEFORE_PERMIT |
| No protected species (BR-02) | 422 SPECIES_PROTECTED (drafts too) |
| Site, at least one lot of that site, at least one species, quota > 0 (trees > 0 for a TREES quota) | 400 VALIDATION_FAILED |
| More than one species: every species has a quota and they add up to the total | 400 VALIDATION_FAILED |
| The permit has not already ended | 400 VALIDATION_FAILED |

Reasons for reject, suspend, reinstate and amend need at least 10 characters (BR-09): 422 REASON_REQUIRED.
A quota below the approved felling (sum of APPROVED `licence.felling_entries`) is refused: 422 QUOTA_BELOW_USED.
Deciding a permit that is not PENDING: 409 ALREADY_DECIDED.

The volume method (SMALIAN, HUBER or NEWTON) is copied from master data when the permit is saved (BR-13).
`PermitExpiryJob` runs at 00:05 Asia/Colombo and sets ACTIVE, SUSPENDED and PENDING permits past their last day to EXPIRED.
Every change is in the audit log (CREATE, UPDATE, APPROVE, REJECT, SUSPEND, REINSTATE, AMEND, EXPIRE).

## For other modules

`FellingPermitService.ref(id)`, `byNumber(no)` and `requireActiveOn(id, date)`: BR-06, the permit must be ACTIVE and its
period must cover the date (`PERMIT_NOT_VALID` otherwise). For FR-06 quota tracking, FR-08 transport permits and FR-15 work orders.

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `licence.felling_permits` | `FellingPermit` | `domain/FellingPermit.java` |
| `licence.permit_lots` | `PermitLot` | `domain/PermitLot.java` |
| `licence.permit_species_quotas` | `PermitSpeciesQuota` | `domain/PermitSpeciesQuota.java` |
| `licence.permit_amendments` | `PermitAmendment` | `domain/PermitAmendment.java` |

Amendments are applied straight away (`status = 'APPLIED'`) because they record a decision the issuing authority has
already made; the authority's reference and the reason are kept with the old and new values.

## Business rules

- **BR-01** permit quota: the amendment never goes below the felled volume
- **BR-02** protected species: `businessrules/br02_protected_species/ProtectedSpeciesRule.java` (checked through master data)
- **BR-06** expired licences and permits block new work
- **BR-07** maker-checker: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-09** no delete, adjust with a reason
- **BR-13** volume method from master data
