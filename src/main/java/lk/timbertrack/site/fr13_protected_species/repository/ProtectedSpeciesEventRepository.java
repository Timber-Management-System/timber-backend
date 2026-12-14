package lk.timbertrack.site.fr13_protected_species.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.site.fr13_protected_species.domain.ProtectedSpeciesEvent;

/** Data access for site.protected_species_events. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ProtectedSpeciesEventRepository extends BaseRepository<ProtectedSpeciesEvent> {
    /** Rows of one parent, oldest first. */
    List<ProtectedSpeciesEvent> findByProtectedSpeciesIdOrderByIdAsc(Long protectedSpeciesId);
}
