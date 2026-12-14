package lk.timbertrack.sales.fr36_quotations_orders.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr36_quotations_orders.domain.Quotation;

/** Data access for sales.quotations. Paging, sorting and filters come from {@link BaseRepository}. */
public interface QuotationRepository extends BaseRepository<Quotation> {

}
