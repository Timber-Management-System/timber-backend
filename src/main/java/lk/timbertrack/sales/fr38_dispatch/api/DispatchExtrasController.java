package lk.timbertrack.sales.fr38_dispatch.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr38_dispatch.service.DispatchExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-38 Dispatch: report, search, print and workflow endpoints (see DispatchExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-38 Dispatch")
public class DispatchExtrasController {

    private final DispatchExtrasService service;

    public DispatchExtrasController(DispatchExtrasService service) {
        this.service = service;
    }

    @GetMapping("/sales/dispatches/{id}/note")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Printable dispatch note (PDF)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-38 is done.")
    public JsonNode note(@PathVariable Long id, @RequestParam Map<String, String> params) {
        return service.note(id, params);
    }
}
