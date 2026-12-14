package lk.timbertrack.licence.fr05_felling_permit.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitSpeciesQuota;

/** Data access for licence.permit_species_quotas. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PermitSpeciesQuotaRepository extends BaseRepository<PermitSpeciesQuota> {
    /** Rows of one parent, oldest first. */
    List<PermitSpeciesQuota> findByPermitIdOrderByIdAsc(Long permitId);
}
