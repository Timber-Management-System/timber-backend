package lk.timbertrack.felling.fr19_offline_capture.repository;

import java.util.Optional;
import java.util.UUID;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.felling.fr19_offline_capture.domain.FieldSyncEntry;

/** Data access for felling.field_sync_entries. Paging, sorting and filters come from {@link BaseRepository}. */
public interface FieldSyncEntryRepository extends BaseRepository<FieldSyncEntry> {

    /** The entry with this phone id (client_uuid is unique). */
    Optional<FieldSyncEntry> findByClientUuid(UUID clientUuid);
}
