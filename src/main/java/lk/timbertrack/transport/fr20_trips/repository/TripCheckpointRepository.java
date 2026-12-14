package lk.timbertrack.transport.fr20_trips.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.transport.fr20_trips.domain.TripCheckpoint;

/** Data access for transport.trip_checkpoints. Paging, sorting and filters come from {@link BaseRepository}. */
public interface TripCheckpointRepository extends BaseRepository<TripCheckpoint> {
    /** Rows of one parent, oldest first. */
    List<TripCheckpoint> findByTripIdOrderByIdAsc(Long tripId);
}
