package lk.timbertrack.finance.fr48_accounting_export.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigResponse;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountingConfig;
import lk.timbertrack.finance.fr48_accounting_export.repository.AccountMappingRepository;
import lk.timbertrack.finance.fr48_accounting_export.repository.AccountingConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-48 Accounting export: business logic for finance.accounting_config.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class AccountingConfigService extends CrudService<AccountingConfig, AccountingConfigRequest, AccountingConfigResponse> {

    private static final Set<String> FILTERS = Set.of("targetFormat", "periodCloseDay", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "targetFormat", "periodCloseDay", "active");
    private static final Set<String> SEARCH = Set.of();

    private final AccountMappingRepository accountMappingRepository;

    public AccountingConfigService(AccountingConfigRepository repository, AuditService audit, AccountMappingRepository accountMappingRepository) {
        super(repository, audit);
        this.accountMappingRepository = accountMappingRepository;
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
        // TODO(FR-48): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(AccountingConfig e, AccountingConfigRequest r) {
        // TODO(FR-48): block changes that the current status does not allow (for example after approval).
    }


    /** finance.account_mappings rows under one accounting_config row. */
    @Transactional(readOnly = true)
    public List<AccountMappingResponse> listMappings(Long id) {
        load(id);
        return accountMappingRepository.findByConfigIdOrderByIdAsc(id).stream().map(AccountMappingMapper::toResponse).toList();
    }

    /** Adds one finance.account_mappings row under a accounting_config row. */
    @Transactional
    public AccountMappingResponse addAccountMapping(Long id, AccountMappingRequest request) {
        load(id);
        // TODO(FR-48): check the parent's status allows new mappings and apply any business rule.
        AccountMapping child = new AccountMapping();
        AccountMappingMapper.apply(request, child);
        child.setConfigId(id);
        child = accountMappingRepository.saveAndFlush(child);
        AccountMappingResponse out = AccountMappingMapper.toResponse(child);
        audit.record("CREATE", "finance.account_mappings", child.getId(), null, out);
        return out;
    }
}
