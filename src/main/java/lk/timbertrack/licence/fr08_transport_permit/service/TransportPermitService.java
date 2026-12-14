package lk.timbertrack.licence.fr08_transport_permit.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitLogRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitLogResponse;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitResponse;
import lk.timbertrack.licence.fr08_transport_permit.domain.TransportPermit;
import lk.timbertrack.licence.fr08_transport_permit.domain.TransportPermitLog;
import lk.timbertrack.licence.fr08_transport_permit.repository.TransportPermitLogRepository;
import lk.timbertrack.licence.fr08_transport_permit.repository.TransportPermitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-08 Transport permit: business logic for licence.transport_permits.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class TransportPermitService extends CrudService<TransportPermit, TransportPermitRequest, TransportPermitResponse> {

    private static final Set<String> FILTERS = Set.of("permitNo", "fellingPermitId", "vehicleId", "validFrom", "validTo", "maxLogs", "route", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "permitNo", "fellingPermitId", "vehicleId", "validFrom", "validTo", "maxM3", "maxLogs", "route", "status");
    private static final Set<String> SEARCH = Set.of("permitNo", "route");

    private final TransportPermitLogRepository transportPermitLogRepository;

    public TransportPermitService(TransportPermitRepository repository, AuditService audit, TransportPermitLogRepository transportPermitLogRepository) {
        super(repository, audit);
        this.transportPermitLogRepository = transportPermitLogRepository;
    }

    @Override
    protected String auditName() {
        return "licence.transport_permits";
    }

    @Override
    protected TransportPermit newEntity() {
        return new TransportPermit();
    }

    @Override
    protected void apply(TransportPermitRequest request, TransportPermit entity) {
        TransportPermitMapper.apply(request, entity);
    }

    @Override
    protected TransportPermitResponse toResponse(TransportPermit entity) {
        return TransportPermitMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(TransportPermitRequest request) {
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
    protected void beforeCreate(TransportPermit e, TransportPermitRequest r) {
        // TODO(FR-08): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(TransportPermit e, TransportPermitRequest r) {
        // TODO(FR-08): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Send for approval. BR-06: the felling permit must be ACTIVE.
     * Status: DRAFT / REJECTED -> PENDING.
     */
    @Transactional
    public TransportPermitResponse submit(Long id, ActionRequest body) {
        // TODO(FR-08): call BR-06 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("DRAFT", "REJECTED"), "PENDING", false, e -> { });
    }

    /**
     * Approve. BR-07: approver must not be the maker.
     * Status: PENDING -> ACTIVE. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public TransportPermitResponse approve(Long id, ActionRequest body) {
        // TODO(FR-08): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "ACTIVE", true, e -> { });
    }

    /**
     * Reject with a reason.
     * Status: PENDING -> REJECTED.
     */
    @Transactional
    public TransportPermitResponse reject(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-08): add any extra checks this step needs.
        return transition(id, body, "reject", Set.of("PENDING"), "REJECTED", false, e -> { });
    }

    /**
     * Cancel the permit.
     * Status: DRAFT / PENDING / ACTIVE -> CANCELLED.
     */
    @Transactional
    public TransportPermitResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-08): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("DRAFT", "PENDING", "ACTIVE"), "CANCELLED", false, e -> { });
    }

    /** licence.transport_permit_logs rows under one transport_permits row. */
    @Transactional(readOnly = true)
    public List<TransportPermitLogResponse> listLogs(Long id) {
        load(id);
        return transportPermitLogRepository.findByTransportPermitIdOrderByIdAsc(id).stream().map(TransportPermitLogMapper::toResponse).toList();
    }

    /** Adds one licence.transport_permit_logs row under a transport_permits row. */
    @Transactional
    public TransportPermitLogResponse addTransportPermitLog(Long id, TransportPermitLogRequest request) {
        load(id);
        // TODO(FR-08): check the parent's status allows new logs and apply any business rule.
        TransportPermitLog child = new TransportPermitLog();
        TransportPermitLogMapper.apply(request, child);
        child.setTransportPermitId(id);
        child = transportPermitLogRepository.saveAndFlush(child);
        TransportPermitLogResponse out = TransportPermitLogMapper.toResponse(child);
        audit.record("CREATE", "licence.transport_permit_logs", child.getId(), null, out);
        return out;
    }
}
