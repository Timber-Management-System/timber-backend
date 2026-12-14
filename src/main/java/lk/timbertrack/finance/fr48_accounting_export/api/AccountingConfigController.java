package lk.timbertrack.finance.fr48_accounting_export.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigResponse;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingConfigService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-48 Accounting export: REST endpoints for finance.accounting_config.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/accounting-export/config")
@Tag(name = "FR-48 Accounting export")
public class AccountingConfigController {

    private final AccountingConfigService service;

    public AccountingConfigController(AccountingConfigService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List accounting config", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<AccountingConfigResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get one accounting config")
    public AccountingConfigResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Create a accounting config", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public AccountingConfigResponse create(@Validated(OnCreate.class) @RequestBody AccountingConfigRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Update a accounting config", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public AccountingConfigResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody AccountingConfigRequest request) {
        return service.update(id, request);
    }

    @GetMapping("/{id}/mappings")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List the mappings of one accounting config")
    public List<AccountMappingResponse> listMappings(@PathVariable Long id) {
        return service.listMappings(id);
    }

    @PostMapping("/{id}/mappings")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the mappings of one accounting config")
    public AccountMappingResponse addAccountMapping(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody AccountMappingRequest request) {
        return service.addAccountMapping(id, request);
    }
}
