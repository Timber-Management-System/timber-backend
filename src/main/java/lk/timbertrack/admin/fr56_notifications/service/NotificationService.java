package lk.timbertrack.admin.fr56_notifications.service;

import java.util.Set;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationResponse;
import lk.timbertrack.admin.fr56_notifications.domain.Notification;
import lk.timbertrack.admin.fr56_notifications.repository.NotificationRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.NotImplementedYetException;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/**
 * FR-56 Notifications: business logic for admin.notifications.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class NotificationService extends CrudService<Notification, NotificationRequest, NotificationResponse> {

    private static final Set<String> FILTERS = Set.of("userId", "type", "severity", "title", "body", "link", "sourceType", "sourceId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "userId", "type", "severity", "title", "body", "link", "sourceType", "sourceId", "readAt", "emailedAt");
    private static final Set<String> SEARCH = Set.of("title");

    public NotificationService(NotificationRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.notifications";
    }

    @Override
    protected Notification newEntity() {
        return new Notification();
    }

    @Override
    protected void apply(NotificationRequest request, Notification entity) {
        NotificationMapper.apply(request, entity);
    }

    @Override
    protected NotificationResponse toResponse(Notification entity) {
        return NotificationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(NotificationRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(Notification e, NotificationRequest r) {
        // TODO(FR-56): add business checks for a new row here (see README.md in this folder).
        e.setUserId(CurrentUser.requireId());
    }

    @Override
    protected void beforeUpdate(Notification e, NotificationRequest r) {
        // TODO(FR-56): block changes that the current status does not allow (for example after approval).
    }

    /** Users only ever see their own rows. */
    @Override
    protected Specification<Notification> scope() {
        Long me = CurrentUser.requireId();
        return (root, query, cb) -> cb.equal(root.get("userId"), me);
    }

    /** Mark one notification as read (set read_at). */
    public NotificationResponse read(Long id, ActionRequest body) {
        // TODO(FR-56): build this step. Load with load(id), check body.version(), change the row, audit it.
        throw new NotImplementedYetException("FR-56", "read on admin.notifications");
    }

}
