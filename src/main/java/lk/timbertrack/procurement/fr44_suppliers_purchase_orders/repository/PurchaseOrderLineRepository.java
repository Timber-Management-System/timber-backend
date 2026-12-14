package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrderLine;

/** Data access for procurement.purchase_order_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PurchaseOrderLineRepository extends BaseRepository<PurchaseOrderLine> {
    /** Rows of one parent, oldest first. */
    List<PurchaseOrderLine> findByPoIdOrderByIdAsc(Long poId);
}
