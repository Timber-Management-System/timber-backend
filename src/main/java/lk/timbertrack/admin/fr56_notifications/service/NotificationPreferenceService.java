package lk.timbertrack.admin.fr56_notifications.service;

import java.util.Set;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferenceRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferenceResponse;
import lk.timbertrack.admin.fr56_notifications.domain.NotificationPreference;
import lk.timbertrack.admin.fr56_notifications.repository.NotificationPreferenceRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/**
 * FR-56 Notifications: business logic for admin.notification_preferences.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class NotificationPreferenceService extends CrudService<NotificationPreference, NotificationPreferenceRequest, NotificationPreferenceResponse> {

    private static final Set<String> FILTERS = Set.of("userId", "type", "inApp", "email");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "userId", "type", "inApp", "email");
    private static final Set<String> SEARCH = Set.of();

    public NotificationPreferenceService(NotificationPreferenceRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.notification_preferences";
    }

    @Override
    protected NotificationPreference newEntity() {
        return new NotificationPreference();
    }

    @Override
    protected void apply(NotificationPreferenceRequest request, NotificationPreference entity) {
        NotificationPreferenceMapper.apply(request, entity);
    }

    @Override
    protected NotificationPreferenceResponse toResponse(NotificationPreference entity) {
        return NotificationPreferenceMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(NotificationPreferenceRequest request) {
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
    protected void beforeCreate(NotificationPreference e, NotificationPreferenceRequest r) {
        // TODO(FR-56): add business checks for a new row here (see README.md in this folder).
        e.setUserId(CurrentUser.requireId());
    }

    @Override
    protected void beforeUpdate(NotificationPreference e, NotificationPreferenceRequest r) {
        // TODO(FR-56): block changes that the current status does not allow (for example after approval).
    }

    /** Users only ever see their own rows. */
    @Override
    protected Specification<NotificationPreference> scope() {
        Long me = CurrentUser.requireId();
        return (root, query, cb) -> cb.equal(root.get("userId"), me);
    }


}
