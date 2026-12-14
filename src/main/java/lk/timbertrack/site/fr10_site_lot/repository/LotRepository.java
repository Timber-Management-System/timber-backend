package lk.timbertrack.site.fr10_site_lot.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.site.fr10_site_lot.domain.Lot;

/** Data access for site.lots. Paging, sorting and filters come from {@link BaseRepository}. */
public interface LotRepository extends BaseRepository<Lot> {
    /** Rows of one parent, oldest first. */
    List<Lot> findBySiteIdOrderByIdAsc(Long siteId);
}
