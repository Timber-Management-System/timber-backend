package lk.timbertrack.sales.fr36_quotations_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr36_quotations_orders.domain.QuotationLine;

/** Data access for sales.quotation_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface QuotationLineRepository extends BaseRepository<QuotationLine> {
    /** Rows of one parent, oldest first. */
    List<QuotationLine> findByQuotationIdOrderByIdAsc(Long quotationId);
}
