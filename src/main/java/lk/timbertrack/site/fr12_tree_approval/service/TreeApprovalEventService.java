package lk.timbertrack.site.fr12_tree_approval.service;

import java.time.Instant;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.site.fr12_tree_approval.api.dto.TreeApprovalEventRequest;
import lk.timbertrack.site.fr12_tree_approval.api.dto.TreeApprovalEventResponse;
import lk.timbertrack.site.fr12_tree_approval.domain.TreeApprovalEvent;
import lk.timbertrack.site.fr12_tree_approval.repository.TreeApprovalEventRepository;
import org.springframework.stereotype.Service;

/**
 * FR-12 Tree approval: business logic for site.tree_approval_events.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class TreeApprovalEventService extends CrudService<TreeApprovalEvent, TreeApprovalEventRequest, TreeApprovalEventResponse> {

    private static final Set<String> FILTERS = Set.of("treeId", "action", "reason", "byUser");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "treeId", "action", "reason", "byUser", "at");
    private static final Set<String> SEARCH = Set.of("action");

    public TreeApprovalEventService(TreeApprovalEventRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "site.tree_approval_events";
    }

    @Override
    protected TreeApprovalEvent newEntity() {
        return new TreeApprovalEvent();
    }

    @Override
    protected void apply(TreeApprovalEventRequest request, TreeApprovalEvent entity) {
        TreeApprovalEventMapper.apply(request, entity);
    }

    @Override
    protected TreeApprovalEventResponse toResponse(TreeApprovalEvent entity) {
        return TreeApprovalEventMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(TreeApprovalEventRequest request) {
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
    protected void beforeCreate(TreeApprovalEvent e, TreeApprovalEventRequest r) {
        // TODO(FR-12): add business checks for a new row here (see README.md in this folder).
        e.setByUser(CurrentUser.idOrNull());
        if (e.getAt() == null) {
            e.setAt(Instant.now());
        }
    }

    @Override
    protected void beforeUpdate(TreeApprovalEvent e, TreeApprovalEventRequest r) {
        // TODO(FR-12): block changes that the current status does not allow (for example after approval).
    }


}
