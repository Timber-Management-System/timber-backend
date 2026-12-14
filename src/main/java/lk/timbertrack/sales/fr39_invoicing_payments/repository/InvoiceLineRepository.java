package lk.timbertrack.sales.fr39_invoicing_payments.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.InvoiceLine;

/** Data access for sales.invoice_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface InvoiceLineRepository extends BaseRepository<InvoiceLine> {
    /** Rows of one parent, oldest first. */
    List<InvoiceLine> findByInvoiceIdOrderByIdAsc(Long invoiceId);
}
