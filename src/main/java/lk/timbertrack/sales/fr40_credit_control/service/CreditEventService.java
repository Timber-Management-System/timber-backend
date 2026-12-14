package lk.timbertrack.sales.fr40_credit_control.service;

import java.time.Instant;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditEventRequest;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditEventResponse;
import lk.timbertrack.sales.fr40_credit_control.domain.CreditEvent;
import lk.timbertrack.sales.fr40_credit_control.repository.CreditEventRepository;
import org.springframework.stereotype.Service;

/**
 * FR-40 Credit control: business logic for sales.credit_events.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class CreditEventService extends CrudService<CreditEvent, CreditEventRequest, CreditEventResponse> {

    private static final Set<String> FILTERS = Set.of("customerId", "event", "fromValue", "toValue", "note", "byUser");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "customerId", "event", "fromValue", "toValue", "note", "byUser", "at");
    private static final Set<String> SEARCH = Set.of("event");

    public CreditEventService(CreditEventRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "sales.credit_events";
    }

    @Override
    protected CreditEvent newEntity() {
        return new CreditEvent();
    }

    @Override
    protected void apply(CreditEventRequest request, CreditEvent entity) {
        CreditEventMapper.apply(request, entity);
    }

    @Override
    protected CreditEventResponse toResponse(CreditEvent entity) {
        return CreditEventMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(CreditEventRequest request) {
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
    protected void beforeCreate(CreditEvent e, CreditEventRequest r) {
        // TODO(FR-40): add business checks for a new row here (see README.md in this folder).
        e.setByUser(CurrentUser.idOrNull());
        if (e.getAt() == null) {
            e.setAt(Instant.now());
        }
    }

    @Override
    protected void beforeUpdate(CreditEvent e, CreditEventRequest r) {
        // TODO(FR-40): block changes that the current status does not allow (for example after approval).
    }


}
