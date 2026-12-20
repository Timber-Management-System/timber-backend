package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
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

    /** Statuses in which the incident itself can no longer be edited. */
    private static final Set<String> LOCKED = Set.of("RESOLVED", "CLOSED");

    private final ReferenceGenerator references;
    private final SafetyIncidentEventRepository safetyIncidentEventRepository;
    private final FieldRecordChecks checks;
    private final FieldRecordLookups lookups;

    public SafetyIncidentService(SafetyIncidentRepository repository, AuditService audit, ReferenceGenerator references,
            SafetyIncidentEventRepository safetyIncidentEventRepository, FieldRecordChecks checks, FieldRecordLookups lookups) {
        super(repository, audit);
        this.references = references;
        this.safetyIncidentEventRepository = safetyIncidentEventRepository;
        this.checks = checks;
        this.lookups = lookups;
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
    protected SafetyIncidentResponse toResponse(SafetyIncident e) {
        return SafetyIncidentMapper.toResponse(e, lookups.names(e.getWorkOrderId(), e.getReportedBy(), null, null, null),
                e.getId() == null ? List.of() : lookups.incidentHistory(e.getId()));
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
        // An incident may be reported against any work order, also a completed one; BR-10 does not apply:
        // a late safety report must never be refused.
        if (e.getWorkOrderId() != null) {
            checks.requireWorkOrder(e.getWorkOrderId());
        }
        if (e.getInjuredCount() == null) {
            e.setInjuredCount(0);
        }
        if (e.getIncidentNo() == null) {
            e.setIncidentNo(references.next("INC"));
        }
        e.setReportedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void afterCreate(SafetyIncident e, SafetyIncidentRequest r) {
        addHistory(e.getId(), "REPORTED", null);
    }

    @Override
    protected void beforeUpdate(SafetyIncident e, SafetyIncidentRequest r) {
        if (LOCKED.contains(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "A " + e.getStatus().toLowerCase(Locale.ROOT) + " incident can't be changed any more");
        }
        if (r.workOrderId() != null) {
            checks.requireWorkOrder(e.getWorkOrderId());
        }
    }

    /**
     * Start the investigation.
     * Status: REPORTED -> UNDER_INVESTIGATION.
     */
    @Transactional
    public SafetyIncidentResponse investigate(Long id, ActionRequest body) {
        transition(id, body, "investigate", Set.of("REPORTED"), "UNDER_INVESTIGATION", false, e -> { });
        addHistory(id, "INVESTIGATE", body.reason());
        return toResponse(load(id));             // with the new history row
    }

    /**
     * Corrective action is needed. The reason says which action.
     * Status: UNDER_INVESTIGATION -> ACTION_REQUIRED.
     */
    @Transactional
    public SafetyIncidentResponse requireAction(Long id, ActionRequest body) {
        requireReason(body);
        transition(id, body, "require-action", Set.of("UNDER_INVESTIGATION"), "ACTION_REQUIRED", false, e -> { });
        addHistory(id, "REQUIRE_ACTION", body.reason());
        return toResponse(load(id));             // with the new history row
    }

    /**
     * Mark resolved. The reason records how it was resolved.
     * Status: UNDER_INVESTIGATION / ACTION_REQUIRED -> RESOLVED.
     */
    @Transactional
    public SafetyIncidentResponse resolve(Long id, ActionRequest body) {
        requireReason(body);
        transition(id, body, "resolve", Set.of("UNDER_INVESTIGATION", "ACTION_REQUIRED"), "RESOLVED", false, e -> { });
        addHistory(id, "RESOLVE", body.reason());
        return toResponse(load(id));             // with the new history row
    }

    /**
     * Close the incident.
     * Status: RESOLVED -> CLOSED.
     */
    @Transactional
    public SafetyIncidentResponse close(Long id, ActionRequest body) {
        SafetyIncident current = load(id);
        if ("RESOLVED".equals(current.getStatus())) {
            MakerCheckerRule.check(current.getReportedBy(), CurrentUser.requireId());      // BR-07: not the reporter
        }
        transition(id, body, "close", Set.of("RESOLVED"), "CLOSED", false, e -> { });
        addHistory(id, "CLOSE", body.reason());
        return toResponse(load(id));             // with the new history row
    }

    /** One history row for a status change, written in the same transaction as the change. */
    private void addHistory(Long incidentId, String action, String note) {
        SafetyIncidentEvent event = new SafetyIncidentEvent();
        event.setIncidentId(incidentId);
        event.setAction(action);
        event.setNote(note);
        event.setByUser(CurrentUser.idOrNull());
        event.setAt(Instant.now());
        safetyIncidentEventRepository.saveAndFlush(event);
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
        SafetyIncident incident = load(id);
        if ("CLOSED".equals(incident.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "A closed incident takes no new events");
        }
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
