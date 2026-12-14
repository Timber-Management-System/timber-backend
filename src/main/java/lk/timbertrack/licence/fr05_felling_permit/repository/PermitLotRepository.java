package lk.timbertrack.licence.fr05_felling_permit.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitLot;

/** Data access for licence.permit_lots. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PermitLotRepository extends BaseRepository<PermitLot> {
    /** Rows of one parent, oldest first. */
    List<PermitLot> findByPermitIdOrderByIdAsc(Long permitId);
}
