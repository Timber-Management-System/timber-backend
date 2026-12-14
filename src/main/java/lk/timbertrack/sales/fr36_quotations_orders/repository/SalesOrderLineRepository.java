package lk.timbertrack.sales.fr36_quotations_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrderLine;

/** Data access for sales.sales_order_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface SalesOrderLineRepository extends BaseRepository<SalesOrderLine> {
    /** Rows of one parent, oldest first. */
    List<SalesOrderLine> findByOrderIdOrderByIdAsc(Long orderId);
}
