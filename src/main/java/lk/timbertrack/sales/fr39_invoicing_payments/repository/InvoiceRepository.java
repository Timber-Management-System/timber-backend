package lk.timbertrack.sales.fr39_invoicing_payments.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.Invoice;

/** Data access for sales.invoices. Paging, sorting and filters come from {@link BaseRepository}. */
public interface InvoiceRepository extends BaseRepository<Invoice> {

}
