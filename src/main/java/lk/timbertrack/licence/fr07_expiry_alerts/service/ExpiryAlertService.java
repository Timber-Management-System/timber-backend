package lk.timbertrack.licence.fr07_expiry_alerts.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.NotImplementedYetException;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiryAlertRequest;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiryAlertResponse;
import lk.timbertrack.licence.fr07_expiry_alerts.domain.ExpiryAlert;
import lk.timbertrack.licence.fr07_expiry_alerts.repository.ExpiryAlertRepository;
import org.springframework.stereotype.Service;

/**
 * FR-07 Expiry alerts: business logic for licence.expiry_alerts.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ExpiryAlertService extends CrudService<ExpiryAlert, ExpiryAlertRequest, ExpiryAlertResponse> {

    private static final Set<String> FILTERS = Set.of("documentKind", "documentId", "expiresOn", "thresholdDays", "acknowledgedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "documentKind", "documentId", "expiresOn", "thresholdDays", "sentAt", "acknowledgedBy");
    private static final Set<String> SEARCH = Set.of("documentKind");

    public ExpiryAlertService(ExpiryAlertRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "licence.expiry_alerts";
    }

    @Override
    protected ExpiryAlert newEntity() {
        return new ExpiryAlert();
    }

    @Override
    protected void apply(ExpiryAlertRequest request, ExpiryAlert entity) {
        ExpiryAlertMapper.apply(request, entity);
    }

    @Override
    protected ExpiryAlertResponse toResponse(ExpiryAlert entity) {
        return ExpiryAlertMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ExpiryAlertRequest request) {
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
    protected void beforeCreate(ExpiryAlert e, ExpiryAlertRequest r) {
        // TODO(FR-07): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(ExpiryAlert e, ExpiryAlertRequest r) {
        // TODO(FR-07): block changes that the current status does not allow (for example after approval).
    }

    /** Acknowledge an alert (set acknowledged_by to the current user). */
    public ExpiryAlertResponse acknowledge(Long id, ActionRequest body) {
        // TODO(FR-07): build this step. Load with load(id), check body.version(), change the row, audit it.
        throw new NotImplementedYetException("FR-07", "acknowledge on licence.expiry_alerts");
    }

}
