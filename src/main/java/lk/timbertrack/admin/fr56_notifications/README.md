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

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/notifications | signed in | Works | List admin.notifications (paging, filters, sort, q) |
| GET | /api/v1/notifications/{id} | signed in | Works | Get one row |
| POST | /api/v1/notifications/{id}/read | signed in | 501 TODO | Mark one notification as read (set read_at). |
| GET | /api/v1/notifications/preferences | signed in | Works | List admin.notification_preferences (paging, filters, sort, q) |
| GET | /api/v1/notifications/preferences/{id} | signed in | Works | Get one row |
| POST | /api/v1/notifications/preferences | signed in | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/notifications/preferences/{id} | signed in | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/notifications/quiet-hours | signed in | Works | List admin.quiet_hours (paging, filters, sort, q) |
| GET | /api/v1/notifications/quiet-hours/{id} | signed in | Works | Get one row |
| POST | /api/v1/notifications/quiet-hours | signed in | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/notifications/quiet-hours/{id} | signed in | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/notifications/read-all | signed in | 501 TODO | Mark all of the current user's notifications as read. |
| GET | /api/v1/notifications/unread-count | signed in | 501 TODO | Number of unread notifications for the bell icon. |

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

## Your TODO list

- [ ] `service/NotificationService.java` → `read` (now 501): Mark one notification as read (set read_at).
- [ ] `service/NotificationPreferenceService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/NotificationPreferenceService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/QuietHoursService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/QuietHoursService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/NotificationsExtrasService.java` → `readAll` (now 501): Mark all of the current user's notifications as read. Replace `JsonNode` with a DTO record.
- [ ] `service/NotificationsExtrasService.java` → `unreadCount` (now 501): Number of unread notifications for the bell icon. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/admin/fr56_notifications/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-56)` and `NotImplementedYetException`.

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
