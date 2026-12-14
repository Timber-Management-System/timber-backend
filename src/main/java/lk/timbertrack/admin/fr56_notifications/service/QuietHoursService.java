package lk.timbertrack.admin.fr56_notifications.service;

import java.util.Set;
import lk.timbertrack.admin.fr56_notifications.api.dto.QuietHoursRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.QuietHoursResponse;
import lk.timbertrack.admin.fr56_notifications.domain.QuietHours;
import lk.timbertrack.admin.fr56_notifications.repository.QuietHoursRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/**
 * FR-56 Notifications: business logic for admin.quiet_hours.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class QuietHoursService extends CrudService<QuietHours, QuietHoursRequest, QuietHoursResponse> {

    private static final Set<String> FILTERS = Set.of("userId", "enabled");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "userId", "startTime", "endTime", "enabled");
    private static final Set<String> SEARCH = Set.of();

    public QuietHoursService(QuietHoursRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.quiet_hours";
    }

    @Override
    protected QuietHours newEntity() {
        return new QuietHours();
    }

    @Override
    protected void apply(QuietHoursRequest request, QuietHours entity) {
        QuietHoursMapper.apply(request, entity);
    }

    @Override
    protected QuietHoursResponse toResponse(QuietHours entity) {
        return QuietHoursMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(QuietHoursRequest request) {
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
    protected void beforeCreate(QuietHours e, QuietHoursRequest r) {
        // TODO(FR-56): add business checks for a new row here (see README.md in this folder).
        e.setUserId(CurrentUser.requireId());
    }

    @Override
    protected void beforeUpdate(QuietHours e, QuietHoursRequest r) {
        // TODO(FR-56): block changes that the current status does not allow (for example after approval).
    }

    /** Users only ever see their own rows. */
    @Override
    protected Specification<QuietHours> scope() {
        Long me = CurrentUser.requireId();
        return (root, query, cb) -> cb.equal(root.get("userId"), me);
    }


}
