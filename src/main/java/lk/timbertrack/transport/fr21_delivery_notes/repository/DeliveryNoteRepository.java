package lk.timbertrack.transport.fr21_delivery_notes.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.transport.fr21_delivery_notes.domain.DeliveryNote;

/** Data access for transport.delivery_notes. Paging, sorting and filters come from {@link BaseRepository}. */
public interface DeliveryNoteRepository extends BaseRepository<DeliveryNote> {

}
