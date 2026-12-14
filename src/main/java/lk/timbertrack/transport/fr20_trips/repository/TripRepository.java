package lk.timbertrack.transport.fr20_trips.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.transport.fr20_trips.domain.Trip;

/** Data access for transport.trips. Paging, sorting and filters come from {@link BaseRepository}. */
public interface TripRepository extends BaseRepository<Trip> {

}
