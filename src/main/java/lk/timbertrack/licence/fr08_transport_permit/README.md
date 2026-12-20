# FR-08 Transport permit

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr08_transport_permit` |
| Java package | `lk.timbertrack.licence.fr08_transport_permit` |
| Frontend folder | `src/modules/licence-permit/fr-08-transport-permit` in timber-frontend |
| Branch | `feature/fr-08-transport-permit` |
| Owner (week plan) | D05 |
| Permission area | `LICENCES_PERMITS` (dispatch: `TRANSPORT` U) |

## Endpoints

Screen S-02.6. No delete (BR-09).

| Method | Path | Action | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/licence-permit/transport-permits | READ | Paged; q, status, scope, parent (felling permit number) |
| GET | /api/v1/licence-permit/transport-permits/form-options | READ | ACTIVE felling permits with quota left, and QR-tagged logs that are still at the site and on no open permit |
| GET | /api/v1/licence-permit/transport-permits/{id} | READ | One permit with its logs and audit trail |
| POST | /api/v1/licence-permit/transport-permits | CREATE | `draft` → DRAFT; otherwise PENDING, or ACTIVE with `issueImmediately` (needs APPROVE) |
| PUT | /api/v1/licence-permit/transport-permits/{id} | UPDATE | Edit a DRAFT or PENDING permit; 409 NOT_EDITABLE otherwise; optional `version` (409 VERSION_CONFLICT) |
| POST | /api/v1/licence-permit/transport-permits/{id}/approve | APPROVE | PENDING → ACTIVE; BR-07 (403 SELF_APPROVAL_NOT_ALLOWED); the felling permit is checked again |
| POST | /api/v1/licence-permit/transport-permits/{id}/reject | APPROVE | PENDING → REJECTED with a reason |
| POST | /api/v1/licence-permit/transport-permits/{id}/dispatch | TRANSPORT U | Next trip → IN_TRANSIT; 409 NOT_DISPATCHABLE; BR-06 after the last day |
| POST | /api/v1/licence-permit/transport-permits/{id}/adjustments | UPDATE | BR-09 adjustment with a reason of 10+ characters, optional new volume |

`permitId` is the permit number from the authority (409 PERMIT_ID_EXISTS when taken); `id` is the record id.

### Checks when a permit is sent (not for a draft)

| Check | Error |
| --- | --- |
| Felling permit ACTIVE and valid today (BR-06) | 422 PERMIT_NOT_VALID |
| Expiry date not passed and not after the felling permit's last day (BR-06) | 400 VALIDATION_FAILED |
| Trip or consignment reference, delivery note, vehicle and route, volume > 0 | 400 VALIDATION_FAILED |
| Each log was felled under the felling permit, is still ACTIVE and is on no other open permit (BR-03) | 422 LOG_NOT_AVAILABLE (drafts too) |

Per trip: one dispatch while ACTIVE. Per consignment: dispatch until `completedTripsCount` reaches `scheduledTripsCount`.
`TransportPermitExpiryJob` (00:06 Asia/Colombo) sets PENDING, ACTIVE and IN_TRANSIT permits past their last day to EXPIRED.
The audit trail on screen is read from the audit log (CREATE, UPDATE, APPROVE, REJECT, DISPATCH, ADJUST, EXPIRE).

`issueImmediately` records a permit the Forest Department has already issued. It needs the APPROVE permission and
leaves `approved_by` empty (BR-07 forbids approving your own record); the audit log keeps who recorded it.

## For other modules

`TransportPermitService.byNumber(no)`, `requireUsable(id, date)` and `checkForTrip(id, date, loadedM3, logCount)`: BR-04, timber moves only under an ACTIVE or
IN_TRANSIT permit valid on that date and within volume/log limits (`TRANSPORT_PERMIT_INVALID` otherwise). For FR-20 trips and FR-21 delivery.

## Tables

| Table | Entity | File |
| --- | --- | --- |
| `licence.transport_permits` | `TransportPermit` | `domain/TransportPermit.java` |
| `licence.transport_permit_logs` | `TransportPermitLog` | `domain/TransportPermitLog.java` |

Columns added in `V2026_12_14_1000__srs_frontend_alignment.sql`, `V2026_12_15_1500__fr08_transport_permit_fields.sql` and `V2026_12_21_0130__fr08_transport_permit_log_active.sql`.

## Business rules

- **BR-03** log traceability, **BR-04** transport permit: `businessrules/br04_transport_permit/TransportPermitRule.java`
- **BR-06** expired permits block new work, **BR-07** maker-checker, **BR-09** adjust with a reason
