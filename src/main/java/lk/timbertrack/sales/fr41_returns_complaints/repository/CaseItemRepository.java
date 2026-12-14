package lk.timbertrack.sales.fr41_returns_complaints.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseItem;

/** Data access for sales.case_items. Paging, sorting and filters come from {@link BaseRepository}. */
public interface CaseItemRepository extends BaseRepository<CaseItem> {
    /** Rows of one parent, oldest first. */
    List<CaseItem> findByCaseIdOrderByIdAsc(Long caseId);
}
