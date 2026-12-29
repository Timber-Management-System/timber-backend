package lk.timbertrack.reporting.wr03_search.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.wr03_search.service.SearchService;
import java.util.List;
import lk.timbertrack.reporting.wr03_search.api.dto.SearchHit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** WR-03 Global search. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "WR-03 Global search")
public class SearchController {

    private final SearchService service;

    public SearchController(SearchService service) {
        this.service = service;
    }

    @GetMapping("/search")
    @Operation(summary = "Search permits, trees, logs, trips, customers, orders and invoices by number or name")
    public List<SearchHit> search(@RequestParam(name = "q", defaultValue = "") String q) {
        return service.search(q);
    }
}
