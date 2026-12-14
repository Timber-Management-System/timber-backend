package lk.timbertrack.inventory.fr30_stock_by_location.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.inventory.fr30_stock_by_location.domain.Location;

/** Data access for inventory.locations. Paging, sorting and filters come from {@link BaseRepository}. */
public interface LocationRepository extends BaseRepository<Location> {

}
