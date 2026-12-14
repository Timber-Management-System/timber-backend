package lk.timbertrack.licence.fr05_felling_permit.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.FellingPermitRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.FellingPermitResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitAmendmentRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitAmendmentResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitLotRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitLotResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSpeciesQuotaRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSpeciesQuotaResponse;
import lk.timbertrack.licence.fr05_felling_permit.domain.FellingPermit;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitAmendment;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitLot;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitSpeciesQuota;
import lk.timbertrack.licence.fr05_felling_permit.repository.FellingPermitRepository;
import lk.timbertrack.licence.fr05_felling_permit.repository.PermitAmendmentRepository;
import lk.timbertrack.licence.fr05_felling_permit.repository.PermitLotRepository;
import lk.timbertrack.licence.fr05_felling_permit.repository.PermitSpeciesQuotaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-05 Felling permit: business logic for licence.felling_permits.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class FellingPermitService extends CrudService<FellingPermit, FellingPermitRequest, FellingPermitResponse> {

    private static final Set<String> FILTERS = Set.of("permitNo", "licenceId", "siteId", "issuingOfficer", "issuedOn", "expiresOn", "status", "approvedBy", "suspendReason");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "permitNo", "licenceId", "siteId", "issuingOfficer", "issuedOn", "expiresOn", "status", "totalQuotaM3", "approvedBy", "approvedAt", "suspendReason");
    private static final Set<String> SEARCH = Set.of("permitNo", "issuingOfficer");

    private final PermitLotRepository permitLotRepository;
    private final PermitSpeciesQuotaRepository permitSpeciesQuotaRepository;
    private final PermitAmendmentRepository permitAmendmentRepository;

    public FellingPermitService(FellingPermitRepository repository, AuditService audit, PermitLotRepository permitLotRepository, PermitSpeciesQuotaRepository permitSpeciesQuotaRepository, PermitAmendmentRepository permitAmendmentRepository) {
        super(repository, audit);
        this.permitLotRepository = permitLotRepository;
        this.permitSpeciesQuotaRepository = permitSpeciesQuotaRepository;
        this.permitAmendmentRepository = permitAmendmentRepository;
    }

    @Override
    protected String auditName() {
        return "licence.felling_permits";
    }

    @Override
    protected FellingPermit newEntity() {
        return new FellingPermit();
    }

    @Override
    protected void apply(FellingPermitRequest request, FellingPermit entity) {
        FellingPermitMapper.apply(request, entity);
    }

    @Override
    protected FellingPermitResponse toResponse(FellingPermit entity) {
        return FellingPermitMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(FellingPermitRequest request) {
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
    protected void beforeCreate(FellingPermit e, FellingPermitRequest r) {
        // TODO(FR-05): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(FellingPermit e, FellingPermitRequest r) {
        // TODO(FR-05): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Send the permit for approval. BR-06: the company licence must be ACTIVE and not expired.
     * Status: DRAFT / REJECTED -> PENDING.
     */
    @Transactional
    public FellingPermitResponse submit(Long id, ActionRequest body) {
        // TODO(FR-05): call BR-06 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("DRAFT", "REJECTED"), "PENDING", false, e -> { });
    }

    /**
     * Approve the permit. BR-07: approver must not be the maker.
     * Status: PENDING -> ACTIVE. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public FellingPermitResponse approve(Long id, ActionRequest body) {
        // TODO(FR-05): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "ACTIVE", true, e -> { });
    }

    /**
     * Reject the permit with a reason.
     * Status: PENDING -> REJECTED.
     */
    @Transactional
    public FellingPermitResponse reject(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-05): add any extra checks this step needs.
        return transition(id, body, "reject", Set.of("PENDING"), "REJECTED", false, e -> { });
    }

    /**
     * Suspend an active permit (store the reason in suspend_reason).
     * Status: ACTIVE -> SUSPENDED.
     */
    @Transactional
    public FellingPermitResponse suspend(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-05): add any extra checks this step needs.
        return transition(id, body, "suspend", Set.of("ACTIVE"), "SUSPENDED", false, e -> e.setSuspendReason(body.reason()));
    }

    /**
     * Close the permit when felling is finished.
     * Status: ACTIVE / SUSPENDED -> CLOSED.
     */
    @Transactional
    public FellingPermitResponse close(Long id, ActionRequest body) {
        // TODO(FR-05): add any extra checks this step needs.
        return transition(id, body, "close", Set.of("ACTIVE", "SUSPENDED"), "CLOSED", false, e -> { });
    }

    /** licence.permit_lots rows under one felling_permits row. */
    @Transactional(readOnly = true)
    public List<PermitLotResponse> listLots(Long id) {
        load(id);
        return permitLotRepository.findByPermitIdOrderByIdAsc(id).stream().map(PermitLotMapper::toResponse).toList();
    }

    /** Adds one licence.permit_lots row under a felling_permits row. */
    @Transactional
    public PermitLotResponse addPermitLot(Long id, PermitLotRequest request) {
        load(id);
        // TODO(FR-05): check the parent's status allows new lots and apply any business rule.
        PermitLot child = new PermitLot();
        PermitLotMapper.apply(request, child);
        child.setPermitId(id);
        child = permitLotRepository.saveAndFlush(child);
        PermitLotResponse out = PermitLotMapper.toResponse(child);
        audit.record("CREATE", "licence.permit_lots", child.getId(), null, out);
        return out;
    }

    /** licence.permit_species_quotas rows under one felling_permits row. */
    @Transactional(readOnly = true)
    public List<PermitSpeciesQuotaResponse> listSpeciesQuotas(Long id) {
        load(id);
        return permitSpeciesQuotaRepository.findByPermitIdOrderByIdAsc(id).stream().map(PermitSpeciesQuotaMapper::toResponse).toList();
    }

    /** Adds one licence.permit_species_quotas row under a felling_permits row. */
    @Transactional
    public PermitSpeciesQuotaResponse addPermitSpeciesQuota(Long id, PermitSpeciesQuotaRequest request) {
        load(id);
        // TODO(FR-05): check the parent's status allows new species-quotas and apply any business rule.
        PermitSpeciesQuota child = new PermitSpeciesQuota();
        PermitSpeciesQuotaMapper.apply(request, child);
        child.setPermitId(id);
        child = permitSpeciesQuotaRepository.saveAndFlush(child);
        PermitSpeciesQuotaResponse out = PermitSpeciesQuotaMapper.toResponse(child);
        audit.record("CREATE", "licence.permit_species_quotas", child.getId(), null, out);
        return out;
    }

    /** licence.permit_amendments rows under one felling_permits row. */
    @Transactional(readOnly = true)
    public List<PermitAmendmentResponse> listAmendments(Long id) {
        load(id);
        return permitAmendmentRepository.findByPermitIdOrderByIdAsc(id).stream().map(PermitAmendmentMapper::toResponse).toList();
    }

    /** Adds one licence.permit_amendments row under a felling_permits row. */
    @Transactional
    public PermitAmendmentResponse addPermitAmendment(Long id, PermitAmendmentRequest request) {
        load(id);
        // TODO(FR-05): check the parent's status allows new amendments and apply any business rule.
        PermitAmendment child = new PermitAmendment();
        PermitAmendmentMapper.apply(request, child);
        child.setPermitId(id);
        child = permitAmendmentRepository.saveAndFlush(child);
        PermitAmendmentResponse out = PermitAmendmentMapper.toResponse(child);
        audit.record("CREATE", "licence.permit_amendments", child.getId(), null, out);
        return out;
    }
}
