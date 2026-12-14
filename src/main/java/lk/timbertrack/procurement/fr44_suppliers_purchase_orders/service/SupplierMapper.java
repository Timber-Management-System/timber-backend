package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service;

import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.Supplier;

/** Plain Java mapping between Supplier and its DTOs. Add a field here when you add a column. */
public final class SupplierMapper {

    private SupplierMapper() {
    }

    public static SupplierResponse toResponse(Supplier e) {
        return new SupplierResponse(
                e.getId(),
                e.getSupplierCode(),
                e.getName(),
                e.getCategory(),
                e.getContactName(),
                e.getPhone(),
                e.getEmail(),
                e.getAddress(),
                e.getTaxNo(),
                e.getPaymentTermsDays(),
                e.getRating(),
                e.getStatus(),
                e.getBlockReason(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SupplierRequest r, Supplier e) {
        if (r.supplierCode() != null) {
            e.setSupplierCode(r.supplierCode());
        }
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.category() != null) {
            e.setCategory(r.category());
        }
        if (r.contactName() != null) {
            e.setContactName(r.contactName());
        }
        if (r.phone() != null) {
            e.setPhone(r.phone());
        }
        if (r.email() != null) {
            e.setEmail(r.email());
        }
        if (r.address() != null) {
            e.setAddress(r.address());
        }
        if (r.taxNo() != null) {
            e.setTaxNo(r.taxNo());
        }
        if (r.paymentTermsDays() != null) {
            e.setPaymentTermsDays(r.paymentTermsDays());
        }
        if (r.rating() != null) {
            e.setRating(r.rating());
        }
        if (r.blockReason() != null) {
            e.setBlockReason(r.blockReason());
        }
    }
}
