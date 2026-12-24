package lk.timbertrack.procurement.fr45_goods_received.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentInput;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentView;
import lk.timbertrack.procurement.fr45_goods_received.service.SupplierPaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "FR-45 Goods received", description = "Supplier payments")
@RequestMapping(ApiPaths.V1 + "/procurement/supplier-payments")
public class SupplierPaymentController {

    private final SupplierPaymentService service;

    public SupplierPaymentController(SupplierPaymentService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "List supplier payments, newest first")
    public List<SupplierPaymentView> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    public SupplierPaymentView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PROCUREMENT, action = Action.CREATE)
    public SupplierPaymentView create(@Valid @RequestBody SupplierPaymentInput input) {
        return service.create(input);
    }

    @PostMapping("/{id}/mark-paid")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.APPROVE)
    public SupplierPaymentView markPaid(@PathVariable Long id, @Valid @RequestBody ActionRequest body) {
        return service.markPaid(id, body);
    }
}
