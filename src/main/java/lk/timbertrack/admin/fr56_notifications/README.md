# FR-56 Notifications

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/admin/fr56_notifications` |
| Java package | `lk.timbertrack.admin.fr56_notifications` |
| Frontend folder | `src/modules/audit-admin/fr-56-notifications` in timber-frontend |
| Branch | `feature/fr-56-notifications` |
| Owner (week plan) | D01 |
| Permission area | any signed-in user (rows are limited to the current user) |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

All endpoints work on the signed-in user's own data only (SDD 10.3 "own", SEC-10). Frontend: `src/modules/audit-admin/fr-56-notifications`.

| Method | Path | State | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/notifications | Done | My notifications, newest first; filters `unread=true`, `module` (FR-56.2) |
| GET | /api/v1/notifications/{id} | Done | One of mine (404 for anyone else's) |
| POST | /api/v1/notifications/read | Done | `{"ids": [...]}` or `{"ids": "all"}`; returns the unread count |
| POST | /api/v1/notifications/{id}/read, /read-all | Done | Same, for one or all |
| POST | /api/v1/notifications/clear | Done | Hides all of mine (cleared_at); rows stay (BR-09) |
| GET | /api/v1/notifications/unread-count | Done | The bell badge |
| GET | /api/v1/notifications/menu-counts | Done | Sidebar badges by menu id, only for areas I may read (FR-56.3) |
| GET, PUT | /api/v1/notifications/preferences/me | Done | Channels per event (in-app, e-mail, SMS) and quiet hours (FR-56.4) |

## Raising a notification from another module

Inject `NotificationService` and call it inside your transaction:

```java
notifications.notifyRoles("permit-expiry", "Permit FP-2026-014 expires in 7 days", "Renew it before 2026-12-22.",
        "/licence-permit/expiry-alerts", "licence.felling_permits", permitId);
notifications.notifyUsers("approval-waiting", List.of(requesterId), title, message, link, sourceType, sourceId);
```

- Receivers: every ACTIVE user whose role is listed for the event in `service/NotificationEvents.java` (same list as the
  frontend `notification.schema.ts`), or the given users.
- Each user's choices apply; critical events always appear in the app and ignore quiet hours.
- E-mail (FR-56.5) goes out after the commit; `email_status` becomes SENT or FAILED. SMS (FR-56.6) waits for an approved provider.
- New event type: add it to `NotificationEvents` and to the frontend list.

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `admin.notifications` | `Notification` | `domain/Notification.java` |
| `admin.notification_preferences` | `NotificationPreference` | `domain/NotificationPreference.java` |
| `admin.quiet_hours` | `QuietHours` | `domain/QuietHours.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__admin_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Status

Done, with tests in `src/test/java/lk/timbertrack/admin/fr56_notifications/`. Migration `V2026_12_15_1100__fr56_notification_channels.sql`
adds `cleared_at`, `email_status` and the SMS choice. Open: SMS provider (PDD 14.1).

## Folder layout

```
fr56_notifications/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/audit-admin/fr-56-notifications` works against your endpoints.
