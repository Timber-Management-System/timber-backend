package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.Supplier;

/** Data access for procurement.suppliers. */
public interface SupplierRepository extends BaseRepository<Supplier> {

    boolean existsBySupplierCode(String supplierCode);

    boolean existsBySupplierCodeAndIdNot(String supplierCode, Long id);
}
