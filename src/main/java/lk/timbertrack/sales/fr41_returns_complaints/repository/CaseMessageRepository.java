package lk.timbertrack.sales.fr41_returns_complaints.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseMessage;

/** Data access for sales.case_messages. Paging, sorting and filters come from {@link BaseRepository}. */
public interface CaseMessageRepository extends BaseRepository<CaseMessage> {
    /** Rows of one parent, oldest first. */
    List<CaseMessage> findByCaseIdOrderByIdAsc(Long caseId);
}
