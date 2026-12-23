package lk.timbertrack.finance.fr48_accounting_export.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ApproveExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunView;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;
import lk.timbertrack.finance.fr48_accounting_export.repository.ExportRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-48 Accounting export: business logic for finance.export_runs.
 * List / get are handled by {@link CrudService}. Approval enforces BR-07 (MakerCheckerRule) on flagged
 * overlapping / PENDING_APPROVAL runs while allowing Accountant self-reconciliation on routine non-overlapping runs.
 */
@Service
public class ExportRunService extends CrudService<ExportRun, ExportRunRequest, ExportRunResponse> {

    private static final Set<String> FILTERS = Set.of(
        "configId", "periodStart", "periodEnd", "fileId", "rowCount", "status", "approvalStatus", "rerunOf", "approvedBy", "overlapFlag");
    private static final Set<String> SORTS = Set.of(
        "id", "createdAt", "updatedAt", "configId", "periodStart", "periodEnd", "fileId", "rowCount", "status", "approvalStatus", "rerunOf", "approvedBy");
    private static final Set<String> SEARCH = Set.of("reference");

    private final ExportRunRepository runRepository;
    private final PostedDataQueryService postedDataQueryService;

    public ExportRunService(
        ExportRunRepository repository,
        AuditService audit,
        PostedDataQueryService postedDataQueryService) {
        super(repository, audit);
        this.runRepository = repository;
        this.postedDataQueryService = postedDataQueryService;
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
        AccountingExportValidator.requirePeriodRange(e.getPeriodStart(), e.getPeriodEnd());
    }

    @Override
    protected void beforeUpdate(ExportRun e, ExportRunRequest r) {
        if ("APPROVED".equals(e.getStatus()) || "APPROVED".equals(e.getApprovalStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Approved export runs are immutable and cannot be modified");
        }
        AccountingExportValidator.validateOptionalPeriodRange(e.getPeriodStart(), e.getPeriodEnd());
    }

    /**
     * Skeleton-compatible approval action using {@link ActionRequest}.
     * Enforces BR-07 (MakerCheckerRule) before transitioning PENDING_APPROVAL / SUCCESS -> APPROVED.
     */
    @Transactional
    public ExportRunResponse approve(Long id, ActionRequest body) {
        ExportRun saved = approveInternal(id, new ApproveExportRunRequest(body.version(), body.reason(), null));
        return ExportRunMapper.toResponse(saved);
    }

    /**
     * Frontend-aligned approval/reconciliation action for POST /finance/accounting-export/runs/{id}/approve.
     * - Overlapping or PENDING_APPROVAL runs enforce strict BR-07 (MakerCheckerRule) and record approved_by.
     * - Routine non-overlapping runs allow Accountant self-reconciliation (reconciled_by recorded, audited as RECONCILE).
     */
    @Transactional
    public ExportRunView approveRun(Long id, ApproveExportRunRequest body) {
        ApproveExportRunRequest req = body == null ? new ApproveExportRunRequest(null, null, null) : body;
        ExportRun saved = approveInternal(id, req);
        return toView(saved);
    }

    /** Returns the CSV or JSON file bytes for a completed export run (409 on FAILED runs). */
    @Transactional(readOnly = true)
    public AccountingExportFileBuilder.RenderedFile download(Long id, String format) {
        ExportRun run = load(id);
        if ("FAILED".equals(run.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Failed export runs do not have a downloadable file");
        }
        String requested = format == null || format.isBlank() ? null : format.trim().toLowerCase();
        if (requested != null && !"csv".equals(requested) && !"json".equals(requested)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "format must be csv or json");
        }
        String defaultFormat = AccountingExportFileBuilder.defaultFormatForMode(run.getExportMode());
        if (run.getContent() != null && (requested == null || requested.equals(defaultFormat))) {
            String fileName = run.getFileName() != null
                ? run.getFileName()
                : AccountingExportFileBuilder.buildFileName(run.getReference(), run.getPeriodStart(), defaultFormat);
            String contentType = run.getContentType() != null
                ? run.getContentType()
                : ("json".equals(defaultFormat)
                   ? AccountingExportFileBuilder.JSON_CONTENT_TYPE
                   : AccountingExportFileBuilder.CSV_CONTENT_TYPE);
            return new AccountingExportFileBuilder.RenderedFile(fileName, contentType, run.getContent());
        }
        return AccountingExportFileBuilder.render(run, requested);
    }

    @Transactional(readOnly = true)
    public ExportRunView toView(ExportRun run) {
        return toViews(List.of(run)).get(0);
    }

    @Transactional(readOnly = true)
    public List<ExportRunView> listViewsNewestFirst() {
        return toViews(runRepository.findAllByOrderByCreatedAtDescIdDesc());
    }

    private List<ExportRunView> toViews(List<ExportRun> runs) {
        if (runs.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = new ArrayList<>();
        for (ExportRun run : runs) {
            if (run.getCreatedBy() != null) {
                userIds.add(run.getCreatedBy());
            }
            if (run.getApprovedBy() != null) {
                userIds.add(run.getApprovedBy());
            }
            if (run.getReconciledBy() != null) {
                userIds.add(run.getReconciledBy());
            }
        }
        Map<Long, String> names = postedDataQueryService.findUserFullNames(userIds);
        return runs.stream().map(r -> ExportRunMapper.toView(r, names)).toList();
    }

    private ExportRun approveInternal(Long id, ApproveExportRunRequest body) {
        ExportRun run = load(id);
        if (body.version() != null) {
            checkVersion(run, body.version());
        }
        String oldStatus = run.getStatus();
        String oldApproval = run.getApprovalStatus();
        if ("FAILED".equals(oldStatus)) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Cannot approve a failed export run");
        }
        if ("APPROVED".equals(oldStatus) || "APPROVED".equals(oldApproval)) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Export run is already approved");
        }

        Long me = CurrentUser.requireId();
        boolean requiresMakerChecker = Boolean.TRUE.equals(run.getOverlapFlag())
            || "PENDING_APPROVAL".equals(oldStatus);
        boolean selfTriggered = run.getCreatedBy() != null && run.getCreatedBy().equals(me);

        String auditAction;
        if (requiresMakerChecker) {
            MakerCheckerRule.check(run.getCreatedBy(), me);
            run.setApprovedBy(me);
            run.setReconciledBy(me);
            auditAction = "APPROVE";
        } else if (selfTriggered) {
            // Routine non-overlapping Accountant self-reconciliation: keep approved_by NULL to respect DB BR-07 CHECK.
            run.setReconciledBy(me);
            auditAction = "RECONCILE";
        } else {
            MakerCheckerRule.check(run.getCreatedBy(), me);
            run.setApprovedBy(me);
            run.setReconciledBy(me);
            auditAction = "APPROVE";
        }

        Instant now = Instant.now();
        String note = body.resolvedNote();
        run.setApprovedAt(now);
        run.setApprovalNote(note);
        run.setApprovalStatus("APPROVED");
        run.setStatus("APPROVED");

        ExportRun saved = runRepository.saveAndFlush(run);

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("status", oldStatus);
        before.put("approvalStatus", oldApproval);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", saved.getStatus());
        after.put("approvalStatus", saved.getApprovalStatus());
        after.put("overlapFlag", Boolean.TRUE.equals(saved.getOverlapFlag()));
        if (note != null) {
            after.put("note", note);
        }
        audit.record(auditAction, auditName(), saved.getId(), before, after);
        return saved;
    }
}
