# API conventions

## Base URL and format

- Base path: `/api/v1`. JSON only (`Content-Type: application/json`), UTF-8.
- JSON fields are camelCase. Dates `YYYY-MM-DD`. Times ISO-8601 in UTC (`2026-12-14T08:30:00Z`).
- Money and volumes are JSON numbers with fixed scale (2 for money, 3 for m³).
- `null` fields are left out of responses.

## Methods

| Method | Use | Success |
| --- | --- | --- |
| `GET /things` | list (paged) | 200 |
| `GET /things/{id}` | one row | 200 |
| `POST /things` | create | 201 |
| `PUT /things/{id}` | partial update: only non-null fields change; `version` required | 200 |
| `POST /things/{id}/<verb>` | an action: `submit`, `approve`, `reject`, `cancel`, `void` ... | 200 |
| `GET /things/{id}/<children>` | child rows | 200 |
| `POST /things/{id}/<children>` | add a child row | 201 |
| `DELETE` | **never** (BR-09) | always 405 `DELETE_NOT_ALLOWED` |

## Paging, sorting, search, filters

```
GET /api/v1/licence-permit/felling-permits?page=1&pageSize=20&sort=expiresOn,asc&q=PER-2026&status=ACTIVE
```

| Parameter | Meaning |
| --- | --- |
| `page` | 1-based page number (default 1) |
| `pageSize` | rows per page (default 20, max 100) |
| `sort` | `field,asc` or `field,desc` (allowed fields only; default `id,desc`) |
| `q` | text search over the resource's search fields (case-insensitive "contains") |
| any field | equality filter, for example `status=ACTIVE`, `siteId=3`. Unknown parameters are ignored |

Response:

```json
{ "items": [ { "id": 7, "...": "..." } ], "page": 1, "pageSize": 20, "totalItems": 134 }
```

## Versions (optimistic locking)

Every row has a `version`. Send the version you loaded in every `PUT` and every action body.
If someone saved first, you get `409 VERSION_CONFLICT`: reload and try again.

```json
PUT  /api/v1/site-tree/sites/3         { "name": "North block", "version": 4 }
POST /api/v1/licence-permit/felling-permits/9/reject  { "version": 2, "reason": "Survey map missing" }
```

`reason` is required for `reject`, `cancel`, `void`, `suspend`, `block`, `bounce` and `request-revision`.

## Idempotency

For a `POST` that creates something, send `Idempotency-Key: <uuid>`. If the same request is sent again
(for example after a timeout or from the offline queue), the API returns the first response instead of
creating a second row. The same key with a different body gives `422 IDEMPOTENCY_KEY_REUSED`;
while the first request is still running, `409 IDEMPOTENCY_IN_PROGRESS`. Keys expire after 24 hours.

## Errors

Every error has the same body (docs/05-error-codes.md):

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Some fields are not valid",
  "fieldErrors": [ { "field": "expiresOn", "message": "must not be null" } ],
  "traceId": "8c1f0c2e-..."
}
```

The `traceId` is also in the `X-Trace-Id` header and in every server log line for that request.
Put it in bug reports.

## Authentication

Session cookie `tms_session` plus CSRF (docs/09-security.md). The frontend calls `GET /auth/csrf` once,
then sends the `XSRF-TOKEN` cookie value in the `X-XSRF-TOKEN` header on every POST and PUT.
Requests must use `credentials: 'include'`.

## Files

- Upload: `POST /api/v1/files` (multipart, field `file`) returns `{ id, sha256, originalName, contentType, sizeBytes }`.
  Then store the `id` in your row (`fileId`). Allowed types: PDF, PNG, JPEG, WebP (checked on the content, not the name). Max 20 MB.
- Download: `GET /api/v1/files/{id}/content`.

## Status values

Use the exact upper-case values from the frontend types, for example felling permits
`DRAFT / PENDING / APPROVED / ACTIVE / SUSPENDED / EXPIRED / REJECTED`. The database has a CHECK constraint for
every status column, so a typo fails with `409 DATA_CONFLICT`.
