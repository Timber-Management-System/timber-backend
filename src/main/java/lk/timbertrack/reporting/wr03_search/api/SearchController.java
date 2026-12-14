package lk.timbertrack.reporting.wr03_search.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.wr03_search.service.SearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** WR-03 Global search (WR-03): report, search, print and workflow endpoints (see SearchService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "WR-03 Global search (WR-03)")
public class SearchController {

    private final SearchService service;

    public SearchController(SearchService service) {
        this.service = service;
    }

    @GetMapping("/search")
    @Operation(summary = "Search permits, trees, logs, trips, customers, orders and invoices by number or name; only return areas the user may READ", description = "Not built yet: returns 501 NOT_IMPLEMENTED until WR-03 is done.")
    public JsonNode search(@RequestParam Map<String, String> params) {
        return service.search(params);
    }
}
