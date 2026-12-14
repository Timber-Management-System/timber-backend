package lk.timbertrack.transport.fr20_trips.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.transport.fr20_trips.domain.TripLog;

/** Data access for transport.trip_logs. Paging, sorting and filters come from {@link BaseRepository}. */
public interface TripLogRepository extends BaseRepository<TripLog> {
    /** Rows of one parent, oldest first. */
    List<TripLog> findByTripIdOrderByIdAsc(Long tripId);
}
