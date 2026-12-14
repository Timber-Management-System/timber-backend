package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentEventRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentEventResponse;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.SafetyIncidentResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.SafetyIncident;
import lk.timbertrack.felling.fr18_equipment_safety.domain.SafetyIncidentEvent;
import lk.timbertrack.felling.fr18_equipment_safety.repository.SafetyIncidentEventRepository;
import lk.timbertrack.felling.fr18_equipment_safety.repository.SafetyIncidentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-18 Equipment, labour and safety: business logic for felling.safety_incidents.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class SafetyIncidentService extends CrudService<SafetyIncident, SafetyIncidentRequest, SafetyIncidentResponse> {

    private static final Set<String> FILTERS = Set.of("incidentNo", "workOrderId", "type", "severity", "description", "injuredCount", "status", "reportedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "incidentNo", "workOrderId", "occurredAt", "type", "severity", "description", "injuredCount", "status", "reportedBy");
    private static final Set<String> SEARCH = Set.of("incidentNo", "type");

    private final ReferenceGenerator references;
    private final SafetyIncidentEventRepository safetyIncidentEventRepository;

    public SafetyIncidentService(SafetyIncidentRepository repository, AuditService audit, ReferenceGenerator references, SafetyIncidentEventRepository safetyIncidentEventRepository) {
        super(repository, audit);
        this.references = references;
        this.safetyIncidentEventRepository = safetyIncidentEventRepository;
    }

    @Override
    protected String auditName() {
        return "felling.safety_incidents";
    }

    @Override
    protected SafetyIncident newEntity() {
        return new SafetyIncident();
    }

    @Override
    protected void apply(SafetyIncidentRequest request, SafetyIncident entity) {
        SafetyIncidentMapper.apply(request, entity);
    }

    @Override
    protected SafetyIncidentResponse toResponse(SafetyIncident entity) {
        return SafetyIncidentMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(SafetyIncidentRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(SafetyIncident e, SafetyIncidentRequest r) {
        // TODO(FR-18): add business checks for a new row here (see README.md in this folder).
        if (e.getIncidentNo() == null) {
            e.setIncidentNo(references.next("INC"));
        }
        e.setReportedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(SafetyIncident e, SafetyIncidentRequest r) {
        // TODO(FR-18): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Start the investigation.
     * Status: REPORTED -> UNDER_INVESTIGATION.
     */
    @Transactional
    public SafetyIncidentResponse investigate(Long id, ActionRequest body) {
        // TODO(FR-18): add any extra checks this step needs.
        return transition(id, body, "investigate", Set.of("REPORTED"), "UNDER_INVESTIGATION", false, e -> { });
    }

    /**
     * Corrective action is needed.
     * Status: UNDER_INVESTIGATION -> ACTION_REQUIRED.
     */
    @Transactional
    public SafetyIncidentResponse requireAction(Long id, ActionRequest body) {
        // TODO(FR-18): add any extra checks this step needs.
        return transition(id, body, "require-action", Set.of("UNDER_INVESTIGATION"), "ACTION_REQUIRED", false, e -> { });
    }

    /**
     * Mark resolved.
     * Status: UNDER_INVESTIGATION / ACTION_REQUIRED -> RESOLVED.
     */
    @Transactional
    public SafetyIncidentResponse resolve(Long id, ActionRequest body) {
        // TODO(FR-18): add any extra checks this step needs.
        return transition(id, body, "resolve", Set.of("UNDER_INVESTIGATION", "ACTION_REQUIRED"), "RESOLVED", false, e -> { });
    }

    /**
     * Close the incident.
     * Status: RESOLVED -> CLOSED.
     */
    @Transactional
    public SafetyIncidentResponse close(Long id, ActionRequest body) {
        // TODO(FR-18): add any extra checks this step needs.
        return transition(id, body, "close", Set.of("RESOLVED"), "CLOSED", false, e -> { });
    }

    /** felling.safety_incident_events rows under one safety_incidents row. */
    @Transactional(readOnly = true)
    public List<SafetyIncidentEventResponse> listEvents(Long id) {
        load(id);
        return safetyIncidentEventRepository.findByIncidentIdOrderByIdAsc(id).stream().map(SafetyIncidentEventMapper::toResponse).toList();
    }

    /** Adds one felling.safety_incident_events row under a safety_incidents row. */
    @Transactional
    public SafetyIncidentEventResponse addSafetyIncidentEvent(Long id, SafetyIncidentEventRequest request) {
        load(id);
        // TODO(FR-18): check the parent's status allows new events and apply any business rule.
        SafetyIncidentEvent child = new SafetyIncidentEvent();
        SafetyIncidentEventMapper.apply(request, child);
        child.setIncidentId(id);
        child.setByUser(CurrentUser.idOrNull());
        if (child.getAt() == null) {
            child.setAt(Instant.now());
        }
        child = safetyIncidentEventRepository.saveAndFlush(child);
        SafetyIncidentEventResponse out = SafetyIncidentEventMapper.toResponse(child);
        audit.record("CREATE", "felling.safety_incident_events", child.getId(), null, out);
        return out;
    }
}
