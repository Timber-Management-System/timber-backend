package lk.timbertrack.sales.fr41_returns_complaints.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseResolution;

/** Data access for sales.case_resolutions. Paging, sorting and filters come from {@link BaseRepository}. */
public interface CaseResolutionRepository extends BaseRepository<CaseResolution> {
    /** Rows of one parent, oldest first. */
    List<CaseResolution> findByCaseIdOrderByIdAsc(Long caseId);
}
