package lk.timbertrack.sawmill.fr26_production_output.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputLineRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputLineResponse;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputResponse;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionWastageRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionWastageResponse;
import lk.timbertrack.sawmill.fr26_production_output.service.ProductionOutputService;
import lk.timbertrack.sawmill.fr26_production_output.service.ProductionSheetService;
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
 * FR-26 Production output: REST endpoints for sawmill.production_outputs.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sawmill/production-output")
@Tag(name = "FR-26 Production output")
public class ProductionOutputController {

    private final ProductionOutputService service;
    private final ProductionSheetService sheets;

    public ProductionOutputController(ProductionOutputService service, ProductionSheetService sheets) {
        this.sheets = sheets;
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List production outputs", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ProductionOutputResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Get one production output")
    public ProductionOutputResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.CREATE)
    @Operation(summary = "Create a production output", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public ProductionOutputResponse create(@Validated(OnCreate.class) @RequestBody ProductionOutputRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Update a production output", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public ProductionOutputResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody ProductionOutputRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/save")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Save the output for review")
    public ProductionOutputResponse save(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.save(id, body);
    }

    @PostMapping("/{id}/post")
    @RequirePermission(area = Area.PRODUCTION, action = Action.APPROVE)
    @Operation(summary = "Post to stock: BR-14 input = output + wastage within tolerance; create stock_items and PRODUCTION movements (FR-31)")
    public ProductionOutputResponse post(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        sheets.postStored(id);
        return service.get(id);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List the lines of one production output")
    public List<ProductionOutputLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one production output")
    public ProductionOutputLineResponse addProductionOutputLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody ProductionOutputLineRequest request) {
        return service.addProductionOutputLine(id, request);
    }

    @GetMapping("/{id}/wastage")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List the wastage of one production output")
    public List<ProductionWastageResponse> listWastage(@PathVariable Long id) {
        return service.listWastage(id);
    }

    @PostMapping("/{id}/wastage")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Add a row to the wastage of one production output")
    public ProductionWastageResponse addProductionWastage(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody ProductionWastageRequest request) {
        return service.addProductionWastage(id, request);
    }
}
