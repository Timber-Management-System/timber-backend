package lk.timbertrack.licence.fr05_felling_permit.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitAmendment;

/** Data access for licence.permit_amendments. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PermitAmendmentRepository extends BaseRepository<PermitAmendment> {
    /** Rows of one parent, oldest first. */
    List<PermitAmendment> findByPermitIdOrderByIdAsc(Long permitId);
}
