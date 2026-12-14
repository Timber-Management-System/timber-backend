package lk.timbertrack.transport.fr20_trips.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripCheckpointRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripCheckpointResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripResponse;
import lk.timbertrack.transport.fr20_trips.domain.Trip;
import lk.timbertrack.transport.fr20_trips.domain.TripCheckpoint;
import lk.timbertrack.transport.fr20_trips.domain.TripLog;
import lk.timbertrack.transport.fr20_trips.repository.TripCheckpointRepository;
import lk.timbertrack.transport.fr20_trips.repository.TripLogRepository;
import lk.timbertrack.transport.fr20_trips.repository.TripRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-20 Trips: business logic for transport.trips.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class TripService extends CrudService<Trip, TripRequest, TripResponse> {

    private static final Set<String> FILTERS = Set.of("tripNo", "transportPermitId", "vehicleId", "driverId", "originSiteId", "destination", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "tripNo", "transportPermitId", "vehicleId", "driverId", "originSiteId", "destination", "plannedDeparture", "departedAt", "arrivedAt", "loadedM3", "distanceKm", "status");
    private static final Set<String> SEARCH = Set.of("tripNo", "destination");

    private final ReferenceGenerator references;
    private final TripLogRepository tripLogRepository;
    private final TripCheckpointRepository tripCheckpointRepository;

    public TripService(TripRepository repository, AuditService audit, ReferenceGenerator references, TripLogRepository tripLogRepository, TripCheckpointRepository tripCheckpointRepository) {
        super(repository, audit);
        this.references = references;
        this.tripLogRepository = tripLogRepository;
        this.tripCheckpointRepository = tripCheckpointRepository;
    }

    @Override
    protected String auditName() {
        return "transport.trips";
    }

    @Override
    protected Trip newEntity() {
        return new Trip();
    }

    @Override
    protected void apply(TripRequest request, Trip entity) {
        TripMapper.apply(request, entity);
    }

    @Override
    protected TripResponse toResponse(Trip entity) {
        return TripMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(TripRequest request) {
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
    protected void beforeCreate(Trip e, TripRequest r) {
        // TODO(FR-20): add business checks for a new row here (see README.md in this folder).
        if (e.getTripNo() == null) {
            e.setTripNo(references.next("TRP"));
        }
    }

    @Override
    protected void beforeUpdate(Trip e, TripRequest r) {
        // TODO(FR-20): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Truck leaves. BR-04: transport permit ACTIVE, valid today, loaded m3 and log count within its limits. Set departed_at.
     * Status: PLANNED -> IN_TRANSIT.
     */
    @Transactional
    public TripResponse depart(Long id, ActionRequest body) {
        // TODO(FR-20): call BR-04 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "depart", Set.of("PLANNED"), "IN_TRANSIT", false, e -> e.setDepartedAt(Instant.now()));
    }

    /**
     * Truck arrives. Set arrived_at, then FR-22 reconciles (BR-11).
     * Status: IN_TRANSIT -> DELIVERED.
     */
    @Transactional
    public TripResponse arrive(Long id, ActionRequest body) {
        // TODO(FR-20): call BR-11 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "arrive", Set.of("IN_TRANSIT"), "DELIVERED", false, e -> e.setArrivedAt(Instant.now()));
    }

    /**
     * Cancel a planned trip.
     * Status: PLANNED -> CANCELLED.
     */
    @Transactional
    public TripResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-20): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("PLANNED"), "CANCELLED", false, e -> { });
    }

    /** transport.trip_logs rows under one trips row. */
    @Transactional(readOnly = true)
    public List<TripLogResponse> listLogs(Long id) {
        load(id);
        return tripLogRepository.findByTripIdOrderByIdAsc(id).stream().map(TripLogMapper::toResponse).toList();
    }

    /** Adds one transport.trip_logs row under a trips row. */
    @Transactional
    public TripLogResponse addTripLog(Long id, TripLogRequest request) {
        load(id);
        // TODO(FR-20): check the parent's status allows new logs and apply any business rule.
        TripLog child = new TripLog();
        TripLogMapper.apply(request, child);
        child.setTripId(id);
        child = tripLogRepository.saveAndFlush(child);
        TripLogResponse out = TripLogMapper.toResponse(child);
        audit.record("CREATE", "transport.trip_logs", child.getId(), null, out);
        return out;
    }

    /** transport.trip_checkpoints rows under one trips row. */
    @Transactional(readOnly = true)
    public List<TripCheckpointResponse> listCheckpoints(Long id) {
        load(id);
        return tripCheckpointRepository.findByTripIdOrderByIdAsc(id).stream().map(TripCheckpointMapper::toResponse).toList();
    }

    /** Adds one transport.trip_checkpoints row under a trips row. */
    @Transactional
    public TripCheckpointResponse addTripCheckpoint(Long id, TripCheckpointRequest request) {
        load(id);
        // TODO(FR-20): check the parent's status allows new checkpoints and apply any business rule.
        TripCheckpoint child = new TripCheckpoint();
        TripCheckpointMapper.apply(request, child);
        child.setTripId(id);
        child = tripCheckpointRepository.saveAndFlush(child);
        TripCheckpointResponse out = TripCheckpointMapper.toResponse(child);
        audit.record("CREATE", "transport.trip_checkpoints", child.getId(), null, out);
        return out;
    }
}
