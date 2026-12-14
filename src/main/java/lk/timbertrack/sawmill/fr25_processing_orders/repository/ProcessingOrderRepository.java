package lk.timbertrack.sawmill.fr25_processing_orders.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingOrder;

/** Data access for sawmill.processing_orders. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ProcessingOrderRepository extends BaseRepository<ProcessingOrder> {

}
