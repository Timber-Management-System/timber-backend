package lk.timbertrack.inventory.fr31_stock_movements.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.inventory.fr31_stock_movements.domain.StockMovement;

/** Data access for inventory.stock_movements. Paging, sorting and filters come from {@link BaseRepository}. */
public interface StockMovementRepository extends BaseRepository<StockMovement> {

}
