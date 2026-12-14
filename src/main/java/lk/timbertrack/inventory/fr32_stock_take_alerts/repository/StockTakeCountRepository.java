package lk.timbertrack.inventory.fr32_stock_take_alerts.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.inventory.fr32_stock_take_alerts.domain.StockTakeCount;

/** Data access for inventory.stock_take_counts. Paging, sorting and filters come from {@link BaseRepository}. */
public interface StockTakeCountRepository extends BaseRepository<StockTakeCount> {
    /** Rows of one parent, oldest first. */
    List<StockTakeCount> findBySessionIdOrderByIdAsc(Long sessionId);
}
