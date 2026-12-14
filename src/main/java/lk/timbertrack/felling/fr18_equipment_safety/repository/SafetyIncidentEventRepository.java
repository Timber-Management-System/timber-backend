package lk.timbertrack.felling.fr18_equipment_safety.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.felling.fr18_equipment_safety.domain.SafetyIncidentEvent;

/** Data access for felling.safety_incident_events. Paging, sorting and filters come from {@link BaseRepository}. */
public interface SafetyIncidentEventRepository extends BaseRepository<SafetyIncidentEvent> {
    /** Rows of one parent, oldest first. */
    List<SafetyIncidentEvent> findByIncidentIdOrderByIdAsc(Long incidentId);
}
