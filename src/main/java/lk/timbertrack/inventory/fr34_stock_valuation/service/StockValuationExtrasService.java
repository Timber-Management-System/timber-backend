package lk.timbertrack.inventory.fr34_stock_valuation.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemResponse;
import lk.timbertrack.inventory.fr29_stock_overview.service.StockItemService;
import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.StockValuationRequest;
import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.StockValuationResponse;
import lk.timbertrack.inventory.fr34_stock_valuation.repository.StockValuationSnapshotRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockValuationExtrasService {

    private final StockItemService stockItemService;
    private final StockValuationService stockValuationService;
    private final StockValuationSnapshotRepository repository;

    public StockValuationExtrasService(
            StockItemService stockItemService,
            StockValuationService stockValuationService,
            StockValuationSnapshotRepository repository) {

        this.stockItemService = stockItemService;
        this.stockValuationService = stockValuationService;
        this.repository = repository;
    }

    /**
     * POST /inventory/stock-valuation/snapshots
     * Creates today's stock valuation snapshots.
     */
    @Transactional
    public List<StockValuationResponse> takeSnapshot() {

        LocalDate snapshotDate = LocalDate.now();

        List<StockValuationResponse> createdSnapshots = new ArrayList<>();

        int pageNumber = 1;

        while (true) {

            PageQuery query = new PageQuery(
                    pageNumber,
                    PageQuery.MAX_SIZE,
                    null,
                    null
            );

            PageResponse<StockItemResponse> stockPage =
                    stockItemService.list(query, Map.of());

            for (StockItemResponse item : stockPage.items()) {

                if (repository.existsBySnapshotDateAndItemId(
                        snapshotDate, item.id())) {
                    continue;
                }

                BigDecimal quantity = item.onHandM3();
                BigDecimal unitCost = item.unitCost();

                BigDecimal value = unitCost == null
                        ? null
                        : quantity.multiply(unitCost)
                                .setScale(2, RoundingMode.HALF_UP);

                StockValuationRequest request = new StockValuationRequest(
                        snapshotDate,
                        item.id(),
                        item.locationId(),
                        quantity,
                        unitCost,
                        value,
                        null
                );

                StockValuationResponse response =
                        stockValuationService.create(request);

                createdSnapshots.add(response);
            }

            if (pageNumber * stockPage.pageSize()
                    >= stockPage.totalItems()) {
                break;
            }

            pageNumber++;
        }

        return createdSnapshots;
    }
}