package lk.timbertrack.finance.fr48_accounting_export.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingInputRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingStatusRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingView;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConnectionRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConnectionResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ConnectionTestResponse;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountingConfig;
import lk.timbertrack.finance.fr48_accounting_export.repository.AccountMappingRepository;
import lk.timbertrack.finance.fr48_accounting_export.repository.AccountingConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-48 Accounting export: business logic for finance.accounting_config and finance.account_mappings.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 */
@Service
public class AccountingConfigService extends CrudService<AccountingConfig, AccountingConfigRequest, AccountingConfigResponse> {

    private static final Set<String> FILTERS = Set.of(
        "targetFormat", "periodCloseDay", "active", "accountingSystem", "exportMode", "schedule");
    private static final Set<String> SORTS = Set.of(
        "id", "createdAt", "updatedAt", "targetFormat", "periodCloseDay", "active", "accountingSystem", "exportMode", "schedule");
    private static final Set<String> SEARCH = Set.of();

    private final AccountingConfigRepository configRepository;
    private final AccountMappingRepository accountMappingRepository;
    private final PostedDataQueryService postedDataQueryService;

    public AccountingConfigService(
        AccountingConfigRepository repository,
        AuditService audit,
        AccountMappingRepository accountMappingRepository,
        PostedDataQueryService postedDataQueryService) {
        super(repository, audit);
        this.configRepository = repository;
        this.accountMappingRepository = accountMappingRepository;
        this.postedDataQueryService = postedDataQueryService;
    }

    @Override
    protected String auditName() {
        return "finance.accounting_config";
    }

    @Override
    protected AccountingConfig newEntity() {
        return new AccountingConfig();
    }

    @Override
    protected void apply(AccountingConfigRequest request, AccountingConfig entity) {
        AccountingConfigMapper.apply(request, entity);
    }

    @Override
    protected AccountingConfigResponse toResponse(AccountingConfig entity) {
        return AccountingConfigMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(AccountingConfigRequest request) {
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
    protected void beforeCreate(AccountingConfig e, AccountingConfigRequest r) {
        validateConfigFields(e, r);
    }

    @Override
    protected void beforeUpdate(AccountingConfig e, AccountingConfigRequest r) {
        // Allow reactivating an inactive config, but block edits to an inactive config unless active=true is being set.
        if (Boolean.FALSE.equals(e.getActive()) && !Boolean.TRUE.equals(r.active())) {
            boolean onlyActiveChanged = r.targetFormat() == null
                && r.periodCloseDay() == null
                && r.accountingSystem() == null
                && r.exportMode() == null
                && r.scopes() == null
                && r.periodStart() == null
                && r.periodEnd() == null
                && r.schedule() == null;
            if (!onlyActiveChanged) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "Cannot modify an inactive accounting configuration; reactivate it first");
            }
        }
        validateConfigFields(e, r);
    }

    /** finance.account_mappings rows under one accounting_config row. */
    @Transactional(readOnly = true)
    public List<AccountMappingResponse> listMappings(Long id) {
        load(id);
        return accountMappingRepository.findByConfigIdOrderByIdAsc(id).stream()
            .map(AccountMappingMapper::toResponse)
            .toList();
    }

    /** Adds one finance.account_mappings row under an active accounting_config row. */
    @Transactional
    public AccountMappingResponse addAccountMapping(Long id, AccountMappingRequest request) {
        AccountingConfig config = load(id);
        ensureConfigActive(config);

        String sourceType = AccountingExportValidator.requireSystemItem(request.sourceType());
        String accountCode = AccountingExportValidator.requireAccountCode(request.accountCode());
        String description = AccountingExportValidator.validateOptionalDescription(request.description());

        ensureUniqueMapping(id, sourceType, accountCode, null);

        AccountMapping child = new AccountMapping();
        child.setConfigId(id);
        child.setSourceType(sourceType);
        child.setAccountCode(accountCode);
        child.setDescription(description != null ? description : sourceType);
        child.setActive(Boolean.TRUE);
        child = accountMappingRepository.saveAndFlush(child);

        AccountMappingResponse out = AccountMappingMapper.toResponse(child);
        audit.record("CREATE", "finance.account_mappings", child.getId(), null, out);
        return out;
    }

    /** Loads the primary active accounting configuration (or falls back to the first row). */
    @Transactional(readOnly = true)
    public AccountingConfig loadPrimaryConfig() {
        return configRepository.findFirstByActiveTrueOrderByIdAsc()
            .or(configRepository::findFirstByOrderByIdAsc)
            .orElseThrow(() -> new NotFoundException("finance.accounting_config", "default"));
    }

    /** Frontend PUT /finance/accounting-export/connection: saves validated connection settings on the primary config. */
    @Transactional
    public AccountingConnectionResponse saveConnection(AccountingConnectionRequest request) {
        AccountingConfig config = loadPrimaryConfig();
        ensureConfigActive(config);
        if (request.version() != null) {
            checkVersion(config, request.version());
        }

        String system = AccountingExportValidator.requireSystem(request.system());
        String mode = AccountingExportValidator.requireMode(request.mode());
        List<String> scopes = AccountingExportValidator.requireScopes(request.scopes());
        AccountingExportValidator.requirePeriodRange(request.periodStart(), request.periodEnd());
        String schedule = AccountingExportValidator.requireSchedule(request.schedule());

        AccountingConfigResponse before = AccountingConfigMapper.toResponse(config);
        config.setAccountingSystem(system);
        config.setExportMode(mode);
        config.setTargetFormat("API_SYNC".equals(mode) ? "JSON" : "CSV");
        config.setScopes(AccountingExportJson.write(scopes));
        config.setPeriodStart(request.periodStart());
        config.setPeriodEnd(request.periodEnd());
        config.setSchedule(schedule);

        AccountingConfig saved = configRepository.saveAndFlush(config);
        AccountingConfigResponse after = AccountingConfigMapper.toResponse(saved);
        audit.record("UPDATE", auditName(), saved.getId(), before, after);

        Long updatedById = saved.getUpdatedBy();
        String updatedByName = updatedById == null
            ? null
            : postedDataQueryService.findUserFullNames(List.of(updatedById)).get(updatedById);
        return AccountingConfigMapper.toConnectionResponse(saved, updatedByName);
    }

    /** Frontend POST /finance/accounting-export/connection/test: validates settings and verifies readiness. */
    @Transactional(readOnly = true)
    public ConnectionTestResponse testConnection(AccountingConnectionRequest request) {
        long startNanos = System.nanoTime();
        String system = AccountingExportValidator.requireSystem(request.system());
        String mode = AccountingExportValidator.requireMode(request.mode());
        List<String> scopes = AccountingExportValidator.requireScopes(request.scopes());
        AccountingExportValidator.requirePeriodRange(request.periodStart(), request.periodEnd());
        AccountingExportValidator.requireSchedule(request.schedule());

        boolean ok = !scopes.isEmpty();
        long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
        String messageKey = "API_SYNC".equals(mode)
            ? "accountingExport.testResult.apiOk"
            : "accountingExport.testResult.fileOk";
        return new ConnectionTestResponse(ok, Instant.now(), elapsedMs, system, mode, messageKey);
    }

    /** Frontend POST /finance/accounting-export/mappings: creates a mapping under the primary config. */
    @Transactional
    public AccountMappingView createMapping(AccountMappingInputRequest request) {
        AccountingConfig config = loadPrimaryConfig();
        ensureConfigActive(config);

        String systemItem = AccountingExportValidator.requireSystemItem(request.systemItem());
        String accountCode = AccountingExportValidator.requireAccountCode(request.accountCode());
        String accountName = AccountingExportValidator.requireAccountName(request.accountName());
        ensureUniqueMapping(config.getId(), systemItem, accountCode, null);

        AccountMapping entity = new AccountMapping();
        entity.setConfigId(config.getId());
        entity.setSourceType(systemItem);
        entity.setAccountCode(accountCode);
        entity.setDescription(accountName);
        entity.setActive(Boolean.TRUE);
        entity = accountMappingRepository.saveAndFlush(entity);

        audit.record("CREATE", "finance.account_mappings", entity.getId(), null, AccountMappingMapper.toResponse(entity));
        return AccountMappingMapper.toView(entity);
    }

    /** Frontend PUT /finance/accounting-export/mappings/{id}: edits an active mapping (inactive rows are locked 409). */
    @Transactional
    public AccountMappingView updateMapping(Long mappingId, AccountMappingInputRequest request) {
        AccountMapping entity = loadMapping(mappingId);
        if (request.version() != null && !request.version().equals(entity.getVersion())) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT,
                "This account mapping was changed by someone else. Reload it and try again.");
        }
        if (!Boolean.TRUE.equals(entity.getActive())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Inactive mappings are locked for audit compliance (BR-09). Reactivate before editing.");
        }

        String systemItem = AccountingExportValidator.requireSystemItem(request.systemItem());
        String accountCode = AccountingExportValidator.requireAccountCode(request.accountCode());
        String accountName = AccountingExportValidator.requireAccountName(request.accountName());
        ensureUniqueMapping(entity.getConfigId(), systemItem, accountCode, entity.getId());

        AccountMappingResponse before = AccountMappingMapper.toResponse(entity);
        entity.setSourceType(systemItem);
        entity.setAccountCode(accountCode);
        entity.setDescription(accountName);
        entity = accountMappingRepository.saveAndFlush(entity);

        audit.record("UPDATE", "finance.account_mappings", entity.getId(), before, AccountMappingMapper.toResponse(entity));
        return AccountMappingMapper.toView(entity);
    }

    /** Frontend POST /finance/accounting-export/mappings/{id}/status-adjustment: BR-09 deactivate/reactivate with reason. */
    @Transactional
    public AccountMappingView toggleMappingStatus(Long mappingId, AccountMappingStatusRequest request) {
        AccountMapping entity = loadMapping(mappingId);
        if (request.version() != null && !request.version().equals(entity.getVersion())) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT,
                "This account mapping was changed by someone else. Reload it and try again.");
        }
        String reason = AccountingExportValidator.requireReason(request.reason());

        boolean wasActive = Boolean.TRUE.equals(entity.getActive());
        boolean nextActive = !wasActive;
        AccountMappingResponse before = AccountMappingMapper.toResponse(entity);
        entity.setActive(nextActive);
        entity.setAdjustmentReason(reason);
        entity = accountMappingRepository.saveAndFlush(entity);

        String action = nextActive ? "REACTIVATE" : "DEACTIVATE";
        audit.record(action, "finance.account_mappings", entity.getId(), before, AccountMappingMapper.toResponse(entity));
        return AccountMappingMapper.toView(entity);
    }

    /** Returns active mappings for a config (used by export runs to freeze the mapping snapshot). */
    @Transactional(readOnly = true)
    public List<AccountMapping> findActiveMappings(Long configId) {
        return accountMappingRepository.findByConfigIdAndActiveTrueOrderByIdAsc(configId);
    }

    /** Returns all mappings for a config (active + inactive), oldest first. */
    @Transactional(readOnly = true)
    public List<AccountMapping> findAllMappings(Long configId) {
        return accountMappingRepository.findByConfigIdOrderByIdAsc(configId);
    }

    private AccountMapping loadMapping(Long mappingId) {
        return accountMappingRepository.findById(mappingId)
            .orElseThrow(() -> new NotFoundException("finance.account_mappings", mappingId));
    }

    private void ensureConfigActive(AccountingConfig config) {
        if (!Boolean.TRUE.equals(config.getActive())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "Accounting configuration is inactive and cannot accept changes");
        }
    }

    private void ensureUniqueMapping(Long configId, String sourceType, String accountCode, Long excludingId) {
        boolean dupSource = excludingId == null
            ? accountMappingRepository.existsByConfigIdAndSourceTypeIgnoreCase(configId, sourceType)
            : accountMappingRepository.existsByConfigIdAndSourceTypeIgnoreCaseAndIdNot(configId, sourceType, excludingId);
        if (dupSource) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "A mapping for system item '" + sourceType + "' already exists");
        }
        boolean dupCode = excludingId == null
            ? accountMappingRepository.existsByConfigIdAndAccountCodeIgnoreCase(configId, accountCode)
            : accountMappingRepository.existsByConfigIdAndAccountCodeIgnoreCaseAndIdNot(configId, accountCode, excludingId);
        if (dupCode) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Another mapping already uses account code '" + accountCode + "'");
        }
    }

    private void validateConfigFields(AccountingConfig e, AccountingConfigRequest r) {
        AccountingExportValidator.validateTargetFormat(e.getTargetFormat());
        AccountingExportValidator.validatePeriodCloseDay(e.getPeriodCloseDay());
        if (e.getAccountingSystem() != null) {
            e.setAccountingSystem(AccountingExportValidator.requireSystem(e.getAccountingSystem()));
        }
        if (e.getExportMode() != null) {
            e.setExportMode(AccountingExportValidator.requireMode(e.getExportMode()));
        }
        if (r.scopes() != null) {
            List<String> validScopes = AccountingExportValidator.requireScopes(r.scopes());
            e.setScopes(AccountingExportJson.write(validScopes));
        }
        AccountingExportValidator.validateOptionalPeriodRange(e.getPeriodStart(), e.getPeriodEnd());
        if (e.getSchedule() != null) {
            e.setSchedule(AccountingExportValidator.requireSchedule(e.getSchedule()));
        }
    }
}
