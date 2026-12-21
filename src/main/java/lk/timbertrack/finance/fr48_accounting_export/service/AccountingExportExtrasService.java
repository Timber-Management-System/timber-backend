package lk.timbertrack.finance.fr48_accounting_export.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingSnapshotItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingView;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConnectionResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingExportWorkspaceResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunView;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.RetryExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.RunAccountingExportRequest;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountingConfig;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;
import lk.timbertrack.finance.fr48_accounting_export.repository.AccountingConfigRepository;
import lk.timbertrack.finance.fr48_accounting_export.repository.ExportRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-48 Accounting export: workspace read, posted-data export execution, and failed-run retry.
 * All exports read strictly from posted/cleared source tables and freeze an immutable mapping snapshot.
 */
@Service
public class AccountingExportExtrasService {

    private static final String RUN_AUDIT_NAME = "finance.export_runs";

    private final AccountingConfigRepository configRepository;
    private final ExportRunRepository runRepository;
    private final AccountingConfigService configService;
    private final ExportRunService runService;
    private final PostedDataQueryService postedDataQueryService;
    private final ReferenceGenerator referenceGenerator;
    private final AuditService audit;

    public AccountingExportExtrasService(
        AccountingConfigRepository configRepository,
        ExportRunRepository runRepository,
        AccountingConfigService configService,
        ExportRunService runService,
        PostedDataQueryService postedDataQueryService,
        ReferenceGenerator referenceGenerator,
        AuditService audit) {
        this.configRepository = configRepository;
        this.runRepository = runRepository;
        this.configService = configService;
        this.runService = runService;
        this.postedDataQueryService = postedDataQueryService;
        this.referenceGenerator = referenceGenerator;
        this.audit = audit;
    }

    /** GET /api/v1/finance/accounting-export: full workspace payload (config, mappings, runs). */
    @Transactional(readOnly = true)
    public AccountingExportWorkspaceResponse getWorkspace() {
        AccountingConfig config = configService.loadPrimaryConfig();
        Map<Long, String> configUserNames = postedDataQueryService.findUserFullNames(
            config.getUpdatedBy() == null ? List.of() : List.of(config.getUpdatedBy()));
        AccountingConnectionResponse configView = AccountingConfigMapper.toConnectionResponse(
            config, configUserNames.get(config.getUpdatedBy()));

        List<AccountMappingView> mappings = configService.findAllMappings(config.getId()).stream()
            .map(AccountMappingMapper::toView)
            .toList();
        List<ExportRunView> runs = runService.listViewsNewestFirst();
        return new AccountingExportWorkspaceResponse(configView, mappings, runs);
    }

    /**
     * POST /api/v1/finance/accounting-export/run (skeleton endpoint):
     * Builds the CSV/JSON export from posted data using active account mappings and inserts a finance.export_runs row.
     */
    @Transactional
    public ExportRunResponse run(RunAccountingExportRequest request) {
        ExportRun saved = executeRun(request, null);
        return ExportRunMapper.toResponse(saved);
    }

    /**
     * POST /api/v1/finance/accounting-export/runs (frontend endpoint):
     * Executes a new export batch and returns the frontend-aligned ExportRunView.
     */
    @Transactional
    public ExportRunView runForWorkspace(RunAccountingExportRequest request) {
        ExportRun saved = executeRun(request, null);
        return runService.toView(saved);
    }

    /**
     * POST /api/v1/finance/accounting-export/runs/{id}/retry:
     * Retries a FAILED export run using its original period, scopes, system, and mode with current active mappings.
     */
    @Transactional
    public ExportRunView retry(Long failedRunId, RetryExportRunRequest request) {
        ExportRun failed = runRepository.findById(failedRunId)
            .orElseThrow(() -> new NotFoundException(RUN_AUDIT_NAME, failedRunId));
        if (!"FAILED".equals(failed.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Only failed export runs can be retried");
        }

        String idempotencyKey = request == null ? null : AccountingExportValidator.trimToNull(request.idempotencyKey());
        List<String> scopes = AccountingExportJson.readStrings(failed.getScopes());
        RunAccountingExportRequest retryReq = new RunAccountingExportRequest(
            failed.getConfigId(),
            failed.getAccountingSystem(),
            failed.getExportMode(),
            scopes.isEmpty() ? null : scopes,
            failed.getPeriodStart(),
            failed.getPeriodEnd(),
            null,
            idempotencyKey,
            failed.getOverlapReason());

        ExportRun saved = executeRun(retryReq, failed.getId());
        return runService.toView(saved);
    }

    private ExportRun executeRun(RunAccountingExportRequest request, Long rerunOfId) {
        if (request == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Export run parameters are required");
        }
        AccountingConfig config = resolveConfig(request.configId());
        if (!Boolean.TRUE.equals(config.getActive())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Cannot run an export with an inactive accounting configuration");
        }

        AccountingExportValidator.requirePeriodRange(request.periodStart(), request.periodEnd());

        String system = request.system() != null
            ? AccountingExportValidator.requireSystem(request.system())
            : AccountingExportValidator.requireSystem(config.getAccountingSystem());
        String mode = request.mode() != null
            ? AccountingExportValidator.requireMode(request.mode())
            : AccountingExportValidator.requireMode(config.getExportMode());
        List<String> scopes = request.scopes() != null && !request.scopes().isEmpty()
            ? AccountingExportValidator.requireScopes(request.scopes())
            : AccountingExportValidator.requireScopes(AccountingExportJson.readStrings(config.getScopes()));
        String overlapReason = AccountingExportValidator.validateOverlapReason(request.overlapReason());
        String idempotencyKey = AccountingExportValidator.trimToNull(request.idempotencyKey());

        String fingerprint = buildFingerprint(config.getId(), system, mode, request.periodStart(), request.periodEnd(), scopes, rerunOfId);
        if (idempotencyKey != null) {
            Optional<ExportRun> existing = runRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                ExportRun found = existing.get();
                if (found.getRequestFingerprint() != null && !found.getRequestFingerprint().equals(fingerprint)) {
                    throw new ApiException(PlatformErrorCode.IDEMPOTENCY_KEY_REUSED,
                        "This idempotencyKey was already used for a different export request");
                }
                return found;
            }
        }

        List<AccountMapping> activeMappings = configService.findActiveMappings(config.getId());
        if (activeMappings.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "At least one active account mapping is required before running an accounting export");
        }

        List<AccountMappingSnapshotItem> snapshot = activeMappings.stream()
            .map(AccountMappingMapper::toSnapshotItem)
            .toList();

        List<String> overlapRefs = findOverlappingRefs(request.periodStart(), request.periodEnd(), scopes);
        boolean overlapFlag = !overlapRefs.isEmpty();

        PostedDataQueryService.AggregationResult aggregation = postedDataQueryService.aggregatePostedData(
            request.periodStart(), request.periodEnd(), scopes, snapshot);

        String reference = referenceGenerator.next("ACC");
        ExportRun run = new ExportRun();
        run.setConfigId(config.getId());
        run.setReference(reference);
        run.setAccountingSystem(system);
        run.setExportMode(mode);
        run.setScopes(AccountingExportJson.write(scopes));
        run.setPeriodStart(request.periodStart());
        run.setPeriodEnd(request.periodEnd());
        run.setRowCount(aggregation.recordCount());
        // Overlapping runs enter PENDING_APPROVAL (strict BR-07); routine non-overlapping runs start as SUCCESS.
        run.setStatus(overlapFlag ? "PENDING_APPROVAL" : "SUCCESS");
        run.setApprovalStatus("PENDING");
        run.setRerunOf(rerunOfId);
        run.setIdempotencyKey(idempotencyKey);
        run.setRequestFingerprint(fingerprint);
        run.setOverlapFlag(overlapFlag);
        run.setOverlapRefs(overlapFlag ? AccountingExportJson.write(overlapRefs) : null);
        run.setOverlapReason(overlapFlag ? overlapReason : null);
        run.setMappingSnapshot(AccountingExportJson.write(snapshot));
        run.setExportLines(AccountingExportJson.write(aggregation.lines()));

        String defaultFormat = AccountingExportFileBuilder.defaultFormatForMode(mode);
        AccountingExportFileBuilder.RenderedFile rendered = AccountingExportFileBuilder.render(run, defaultFormat);
        run.setFileName(rendered.fileName());
        run.setContentType(rendered.contentType());
        run.setSizeBytes(rendered.content().length);
        run.setContent(rendered.content());

        ExportRun saved = runRepository.saveAndFlush(run);

        Map<String, Object> auditData = new LinkedHashMap<>();
        auditData.put("reference", saved.getReference());
        auditData.put("system", saved.getAccountingSystem());
        auditData.put("mode", saved.getExportMode());
        auditData.put("periodStart", saved.getPeriodStart().toString());
        auditData.put("periodEnd", saved.getPeriodEnd().toString());
        auditData.put("scopes", scopes);
        auditData.put("rowCount", saved.getRowCount());
        auditData.put("status", saved.getStatus());
        auditData.put("overlapFlag", overlapFlag);
        if (overlapFlag) {
            auditData.put("overlapRefs", overlapRefs);
        }
        if (rerunOfId != null) {
            auditData.put("rerunOf", rerunOfId);
        }
        audit.record(rerunOfId == null ? "RUN" : "RETRY", RUN_AUDIT_NAME, saved.getId(), null, auditData);
        return saved;
    }

    private AccountingConfig resolveConfig(Long configId) {
        if (configId == null) {
            return configService.loadPrimaryConfig();
        }
        return configRepository.findById(configId)
            .orElseThrow(() -> new NotFoundException("finance.accounting_config", configId));
    }

    private List<String> findOverlappingRefs(LocalDate periodStart, LocalDate periodEnd, List<String> requestedScopes) {
        Set<String> scopeSet = new LinkedHashSet<>(requestedScopes);
        List<ExportRun> candidates = runRepository
            .findByStatusNotAndPeriodStartLessThanEqualAndPeriodEndGreaterThanEqualOrderByCreatedAtDescIdDesc(
                "FAILED", periodEnd, periodStart);
        List<String> refs = new ArrayList<>();
        for (ExportRun candidate : candidates) {
            List<String> priorScopes = AccountingExportJson.readStrings(candidate.getScopes());
            boolean sharesScope = priorScopes.isEmpty() || priorScopes.stream().anyMatch(scopeSet::contains);
            if (sharesScope) {
                refs.add(candidate.getReference() != null ? candidate.getReference() : "ACC-" + candidate.getId());
            }
        }
        return refs;
    }

    private static String buildFingerprint(
        Long configId,
        String system,
        String mode,
        LocalDate periodStart,
        LocalDate periodEnd,
        List<String> scopes,
        Long rerunOfId) {
        return configId + "|" + system + "|" + mode + "|" + periodStart + "|" + periodEnd + "|"
            + String.join(",", scopes) + "|" + (rerunOfId == null ? "" : rerunOfId);
    }
}
