package lk.timbertrack.sales.fr39_invoicing_payments.service;

import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceLineRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceLineResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.InvoiceLine;

/** Plain Java mapping between InvoiceLine and its DTOs. Add a field here when you add a column. */
public final class InvoiceLineMapper {

    private InvoiceLineMapper() {
    }

    public static InvoiceLineResponse toResponse(InvoiceLine e) {
        return new InvoiceLineResponse(
                e.getId(),
                e.getInvoiceId(),
                e.getSpeciesId(),
                e.getGrade(),
                e.getQuantityM3(),
                e.getUnitPrice(),
                e.getTaxRate(),
                e.getLineTotal(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(InvoiceLineRequest r, InvoiceLine e) {
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.grade() != null) {
            e.setGrade(r.grade());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.unitPrice() != null) {
            e.setUnitPrice(r.unitPrice());
        }
        if (r.taxRate() != null) {
            e.setTaxRate(r.taxRate());
        }
        if (r.lineTotal() != null) {
            e.setLineTotal(r.lineTotal());
        }
    }
}
