# FR-09 Permit documents

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr09_permit_documents` |
| Java package | `lk.timbertrack.licence.fr09_permit_documents` |
| Frontend folder | `src/modules/licence-permit/fr-09-permit-documents` in timber-frontend |
| Branch | `feature/fr-09-permit-documents` |
| Owner (week plan) | D05 |
| Permission area | `LICENCES_PERMITS` |

## Endpoints

Screens S-02.7 (documents) and S-18.5 (compliance reports). No delete (BR-09).

| Method | Path | Action | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/licence-permit/permit-documents | READ | Paged, newest first; q, category, status, format, linkedRef |
| GET | /api/v1/licence-permit/permit-documents/linkable-permits | READ | Licences, felling and transport permits a scan can belong to, with `expired` (BR-06) |
| GET | /api/v1/licence-permit/permit-documents/{id} | READ | One document with its audit trail |
| GET | /api/v1/licence-permit/permit-documents/{id}/file | READ | The file; a compliance report download is logged |
| POST | /api/v1/licence-permit/permit-documents | CREATE | Multipart upload: file, category, linkedRef, title, note?, replacesId?, checksumSha256? |
| POST | /api/v1/licence-permit/permit-documents/{id}/verify | APPROVE | PENDING_REVIEW → VERIFIED; not by the uploader (BR-07) |
| POST | /api/v1/licence-permit/permit-documents/{id}/reject | APPROVE | PENDING_REVIEW → REJECTED with a reason; the file is kept |
| POST | /api/v1/licence-permit/permit-documents/{id}/legal-hold | APPROVE | `{ active, reason }`: place or release a legal hold |
| POST | /api/v1/licence-permit/permit-documents/compliance-reports | CREATE | `{ periodFrom, periodTo, scope }`: PDF of the verified documents → REGULATOR_READY |

### Upload rules

| Check | Error |
| --- | --- |
| Category is COMPANY_LICENCE, FELLING_PERMIT or TRANSPORT_PERMIT; title given; linked record exists | 400 VALIDATION_FAILED |
| The linked record is not expired, rejected, cancelled or closed (BR-06) | 409 BR06_PERMIT_EXPIRED |
| PDF, JPEG or PNG (type read from the bytes) | 400 INVALID_FILE |
| `checksumSha256`, when sent, equals the SHA-256 of the stored bytes | 422 CHECKSUM_MISMATCH |
| `replacesId` is the latest revision of a document of the same record | 409 NOT_REPLACEABLE |

A replacement is the next revision (`version` 2 = v2.0); the earlier one stays and shows `supersededByDocId` (BR-09).
Every document is kept for 7 years (`retainUntil`) and never deleted. Document numbers are `DOC-yyyy-nnnnnn`.

The compliance report includes the latest VERIFIED revision of each document uploaded in the period (Colombo days),
within the scope. Each row shows the document, its linked licence or permit, revision, verifier and SHA-256.

The audit trail on screen is read from the audit log: UPLOADED, VERIFIED, REJECTED, ADJUSTED (an older revision was
replaced), LEGAL_HOLD_PLACED, LEGAL_HOLD_RELEASED, GENERATED, DOWNLOADED.

## Tables

| Table | Entity | File |
| --- | --- | --- |
| `licence.permit_documents` | `PermitDocument` | `domain/PermitDocument.java` |

Columns added in `V2026_12_14_1000__srs_frontend_alignment.sql` and `V2026_12_15_1600__fr09_permit_document_fields.sql`. Files are in `admin.files` (`FileStorageService`).

## Open point

The generic `GET /api/v1/files/{id}/content` still serves any stored file to any signed-in user. Screens should use
`/permit-documents/{id}/file`, which checks the LICENCES_PERMITS read permission.
