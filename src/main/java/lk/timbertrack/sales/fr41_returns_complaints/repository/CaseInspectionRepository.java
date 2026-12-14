package lk.timbertrack.sales.fr41_returns_complaints.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseInspection;

/** Data access for sales.case_inspections. Paging, sorting and filters come from {@link BaseRepository}. */
public interface CaseInspectionRepository extends BaseRepository<CaseInspection> {
    /** Rows of one parent, oldest first. */
    List<CaseInspection> findByCaseIdOrderByIdAsc(Long caseId);
}
