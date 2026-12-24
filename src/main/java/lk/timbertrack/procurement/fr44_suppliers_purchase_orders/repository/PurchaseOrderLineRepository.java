package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrderLine;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderLineRepository extends BaseRepository<PurchaseOrderLine> {

    List<PurchaseOrderLine> findByPoIdOrderByIdAsc(Long poId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select line from PurchaseOrderLine line where line.id = :id")
    Optional<PurchaseOrderLine> findByIdForUpdate(@Param("id") Long id);
}
