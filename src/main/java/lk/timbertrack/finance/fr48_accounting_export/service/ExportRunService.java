package lk.timbertrack.finance.fr48_accounting_export.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunResponse;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;
import lk.timbertrack.finance.fr48_accounting_export.repository.ExportRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-48 Accounting export: business logic for finance.export_runs.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ExportRunService extends CrudService<ExportRun, ExportRunRequest, ExportRunResponse> {

    private static final Set<String> FILTERS = Set.of("configId", "periodStart", "periodEnd", "fileId", "rowCount", "status", "rerunOf", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "configId", "periodStart", "periodEnd", "fileId", "rowCount", "status", "rerunOf", "approvedBy");
    private static final Set<String> SEARCH = Set.of();

    public ExportRunService(ExportRunRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "finance.export_runs";
    }

    @Override
    protected ExportRun newEntity() {
        return new ExportRun();
    }

    @Override
    protected void apply(ExportRunRequest request, ExportRun entity) {
        ExportRunMapper.apply(request, entity);
    }

    @Override
    protected ExportRunResponse toResponse(ExportRun entity) {
        return ExportRunMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ExportRunRequest request) {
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
    protected void beforeCreate(ExportRun e, ExportRunRequest r) {
        // TODO(FR-48): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(ExportRun e, ExportRunRequest r) {
        // TODO(FR-48): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Approve the export run before the file is released. BR-07 maker-checker.
     * Status: PENDING_APPROVAL -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public ExportRunResponse approve(Long id, ActionRequest body) {
        // TODO(FR-48): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING_APPROVAL"), "APPROVED", true, e -> { });
    }

}
