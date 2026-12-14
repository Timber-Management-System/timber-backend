package lk.timbertrack.sawmill.fr28_quality_grading.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr28_quality_grading.domain.InspectionEvidence;

/** Data access for sawmill.inspection_evidence. Paging, sorting and filters come from {@link BaseRepository}. */
public interface InspectionEvidenceRepository extends BaseRepository<InspectionEvidence> {
    /** Rows of one parent, oldest first. */
    List<InspectionEvidence> findByInspectionIdOrderByIdAsc(Long inspectionId);
}
