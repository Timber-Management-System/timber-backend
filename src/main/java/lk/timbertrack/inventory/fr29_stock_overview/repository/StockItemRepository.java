package lk.timbertrack.inventory.fr29_stock_overview.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.inventory.fr29_stock_overview.domain.StockItem;

/** Data access for inventory.stock_items. Paging, sorting and filters come from {@link BaseRepository}. */
public interface StockItemRepository extends BaseRepository<StockItem> {

}
