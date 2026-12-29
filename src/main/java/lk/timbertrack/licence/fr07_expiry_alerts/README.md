# FR-07 Expiry alerts

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr07_expiry_alerts` |
| Java package | `lk.timbertrack.licence.fr07_expiry_alerts` |
| Frontend folder | `src/modules/licence-permit/fr-07-expiry-alerts` in timber-frontend |
| Branch | `feature/fr-07-expiry-alerts` |
| Owner (week plan) | D04 |
| Permission area | `LICENCES_PERMITS` |

Contract: the frontend's `docs/api/fr-06-fr-07-proposed-contract.md`; reference implementation `utils/alert-server.ts`.

## Endpoints

| Method | Path | Action | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/licence-permit/expiry/documents | READ | Company licences, felling permits and transport permits with issue and expiry dates |
| GET | /api/v1/licence-permit/expiry/alerts | READ | Every alert ever raised, newest first; `open=true` for the unacknowledged ones |
| POST | /api/v1/licence-permit/expiry/alerts/{id}/acknowledge | UPDATE | Acknowledge; idempotent (the first person and time stay) |

## The daily job

`ExpiryAlertJob` runs at 06:00 Asia/Colombo (`timbertrack.jobs.expiry-alert.cron`), with ShedLock.

1. Watched: ACTIVE company licences, ACTIVE or SUSPENDED felling permits, ACTIVE or IN_TRANSIT transport permits.
2. `days = expiresOn - today` in Colombo days. A document is valid THROUGH its expiry date.
3. Band: 7 days or fewer (`critical`), 14 (`urgent`), 30 (`notice`), or EXPIRED once the date has passed (`expired`).
4. One alert per document, per expiry date, per band (unique constraint, `ON CONFLICT DO NOTHING`): safe to re-run.
   A missed run does not back-fill older bands. A renewal (new expiry date) starts a new cycle.
5. Each new alert sends the `permit-expiry` notification (FR-56) and records `notificationStatus` SENT or FAILED.
6. Alerts are never deleted. Acknowledging is stored and shared by everyone.

## Tables

| Table | Entity | File |
| --- | --- | --- |
| `licence.expiry_alerts` | `ExpiryAlert` | `domain/ExpiryAlert.java` |

`threshold_days` is 30, 14, 7, or -1 for EXPIRED. Columns added in `V2026_12_15_1400__fr07_expiry_alert_fields.sql`.

## Business rules

- **BR-06** expired licences and permits block new work: the alerts give people time to renew before that happens.
