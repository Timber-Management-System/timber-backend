package lk.timbertrack.transport.fr22_reconciliation.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationResponse;
import lk.timbertrack.transport.fr22_reconciliation.domain.Reconciliation;
import lk.timbertrack.transport.fr22_reconciliation.repository.ReconciliationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-22 Trip reconciliation: business logic for transport.reconciliations.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ReconciliationService extends CrudService<Reconciliation, ReconciliationRequest, ReconciliationResponse> {

    private static final Set<String> FILTERS = Set.of("tripId", "status", "reason", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "tripId", "expectedM3", "receivedM3", "differenceM3", "differencePct", "status", "reason", "approvedBy", "approvedAt");
    private static final Set<String> SEARCH = Set.of("reason");

    public ReconciliationService(ReconciliationRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "transport.reconciliations";
    }

    @Override
    protected Reconciliation newEntity() {
        return new Reconciliation();
    }

    @Override
    protected void apply(ReconciliationRequest request, Reconciliation entity) {
        ReconciliationMapper.apply(request, entity);
    }

    @Override
    protected ReconciliationResponse toResponse(Reconciliation entity) {
        return ReconciliationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ReconciliationRequest request) {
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
    protected void beforeCreate(Reconciliation e, ReconciliationRequest r) {
        // TODO(FR-22): On create: BR-11 TransportToleranceRule decides MATCHED or FLAGGED from expected_m3 and received_m3 (default tolerance 2%).
    }

    @Override
    protected void beforeUpdate(Reconciliation e, ReconciliationRequest r) {
        // TODO(FR-22): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Accept a flagged difference with a reason. BR-07: approver must not be the maker.
     * Status: FLAGGED -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public ReconciliationResponse approve(Long id, ActionRequest body) {
        // TODO(FR-22): call BR-07, BR-11 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("FLAGGED"), "APPROVED", true, e -> { });
    }

}
