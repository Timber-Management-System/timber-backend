package lk.timbertrack.procurement.fr45_goods_received.api;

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
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineResponse;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedResponse;
import lk.timbertrack.procurement.fr45_goods_received.service.GoodsReceivedService;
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
 * FR-45 Goods received: REST endpoints for procurement.goods_received.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/procurement/goods-received")
@Tag(name = "FR-45 Goods received")
public class GoodsReceivedController {

    private final GoodsReceivedService service;

    public GoodsReceivedController(GoodsReceivedService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "List goods received", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<GoodsReceivedResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "Get one goods received")
    public GoodsReceivedResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PROCUREMENT, action = Action.CREATE)
    @Operation(summary = "Create a goods received", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public GoodsReceivedResponse create(@Validated(OnCreate.class) @RequestBody GoodsReceivedRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.UPDATE)
    @Operation(summary = "Update a goods received", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public GoodsReceivedResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody GoodsReceivedRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/post")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.APPROVE)
    @Operation(summary = "Post the GRN: update purchase_order_lines.received_qty and post an IN stock movement per line (FR-31)")
    public GoodsReceivedResponse post(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.post(id, body);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "List the lines of one goods received")
    public List<GoodsReceivedLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PROCUREMENT, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one goods received")
    public GoodsReceivedLineResponse addGoodsReceivedLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody GoodsReceivedLineRequest request) {
        return service.addGoodsReceivedLine(id, request);
    }
}
