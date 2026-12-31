
package lk.timbertrack.inventory.fr34_stock_valuation.repository;

import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.inventory.fr34_stock_valuation.domain.StockValuationSnapshot;

public interface StockValuationSnapshotRepository
        extends BaseRepository<StockValuationSnapshot> {

    boolean existsBySnapshotDateAndItemId(LocalDate snapshotDate, Long itemId);
}
