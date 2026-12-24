package lk.timbertrack.procurement.fr45_goods_received.api;

import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentResponse;
import lk.timbertrack.procurement.fr45_goods_received.service.SupplierPaymentService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/procurement/supplier-payments")
public class SupplierPaymentController {

    private final SupplierPaymentService service;

    public SupplierPaymentController(SupplierPaymentService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    public PageResponse<SupplierPaymentResponse> list(
            @ParameterObject PageQuery page,
            @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    public SupplierPaymentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PROCUREMENT, action = Action.CREATE)
    public SupplierPaymentResponse create(
            @Validated(OnCreate.class) @RequestBody SupplierPaymentRequest request) {
        return service.create(request);
    }
}
