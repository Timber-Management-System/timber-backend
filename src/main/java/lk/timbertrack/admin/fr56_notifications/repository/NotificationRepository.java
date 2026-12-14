package lk.timbertrack.admin.fr56_notifications.repository;

import lk.timbertrack.admin.fr56_notifications.domain.Notification;
import lk.timbertrack.core.persistence.BaseRepository;

/** Data access for admin.notifications. Paging, sorting and filters come from {@link BaseRepository}. */
public interface NotificationRepository extends BaseRepository<Notification> {

}
