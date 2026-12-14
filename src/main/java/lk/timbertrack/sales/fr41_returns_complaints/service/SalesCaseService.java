package lk.timbertrack.sales.fr41_returns_complaints.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInspectionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInspectionResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseItemRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseItemResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseMessageRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseMessageResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseResolutionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseResolutionResponse;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.SalesCaseRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.SalesCaseResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseInspection;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseItem;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseMessage;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseResolution;
import lk.timbertrack.sales.fr41_returns_complaints.domain.SalesCase;
import lk.timbertrack.sales.fr41_returns_complaints.repository.CaseInspectionRepository;
import lk.timbertrack.sales.fr41_returns_complaints.repository.CaseItemRepository;
import lk.timbertrack.sales.fr41_returns_complaints.repository.CaseMessageRepository;
import lk.timbertrack.sales.fr41_returns_complaints.repository.CaseResolutionRepository;
import lk.timbertrack.sales.fr41_returns_complaints.repository.SalesCaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-41 Returns and complaints: business logic for sales.cases.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class SalesCaseService extends CrudService<SalesCase, SalesCaseRequest, SalesCaseResponse> {

    private static final Set<String> FILTERS = Set.of("caseNo", "type", "customerId", "invoiceId", "orderId", "channel", "category", "description", "status", "assignedTo", "dueBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "caseNo", "type", "customerId", "invoiceId", "orderId", "channel", "category", "description", "status", "assignedTo", "raisedAt", "dueBy");
    private static final Set<String> SEARCH = Set.of("caseNo", "category");

    private final ReferenceGenerator references;
    private final CaseItemRepository caseItemRepository;
    private final CaseInspectionRepository caseInspectionRepository;
    private final CaseResolutionRepository caseResolutionRepository;
    private final CaseMessageRepository caseMessageRepository;

    public SalesCaseService(SalesCaseRepository repository, AuditService audit, ReferenceGenerator references, CaseItemRepository caseItemRepository, CaseInspectionRepository caseInspectionRepository, CaseResolutionRepository caseResolutionRepository, CaseMessageRepository caseMessageRepository) {
        super(repository, audit);
        this.references = references;
        this.caseItemRepository = caseItemRepository;
        this.caseInspectionRepository = caseInspectionRepository;
        this.caseResolutionRepository = caseResolutionRepository;
        this.caseMessageRepository = caseMessageRepository;
    }

    @Override
    protected String auditName() {
        return "sales.cases";
    }

    @Override
    protected SalesCase newEntity() {
        return new SalesCase();
    }

    @Override
    protected void apply(SalesCaseRequest request, SalesCase entity) {
        SalesCaseMapper.apply(request, entity);
    }

    @Override
    protected SalesCaseResponse toResponse(SalesCase entity) {
        return SalesCaseMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(SalesCaseRequest request) {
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
    protected void beforeCreate(SalesCase e, SalesCaseRequest r) {
        // TODO(FR-41): add business checks for a new row here (see README.md in this folder).
        if (e.getCaseNo() == null) {
            e.setCaseNo(references.next("CASE"));
        }
        if (e.getRaisedAt() == null) {
            e.setRaisedAt(Instant.now());
        }
    }

    @Override
    protected void beforeUpdate(SalesCase e, SalesCaseRequest r) {
        // TODO(FR-41): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Start the inspection.
     * Status: OPEN -> INSPECTION.
     */
    @Transactional
    public SalesCaseResponse inspect(Long id, ActionRequest body) {
        // TODO(FR-41): add any extra checks this step needs.
        return transition(id, body, "inspect", Set.of("OPEN"), "INSPECTION", false, e -> { });
    }

    /**
     * Propose a resolution.
     * Status: INSPECTION -> AWAITING_APPROVAL.
     */
    @Transactional
    public SalesCaseResponse propose(Long id, ActionRequest body) {
        // TODO(FR-41): add any extra checks this step needs.
        return transition(id, body, "propose", Set.of("INSPECTION"), "AWAITING_APPROVAL", false, e -> { });
    }

    /**
     * Approve the resolution (credit note / replacement). BR-07 maker-checker on the resolution.
     * Status: AWAITING_APPROVAL -> RESOLVED.
     */
    @Transactional
    public SalesCaseResponse resolve(Long id, ActionRequest body) {
        // TODO(FR-41): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "resolve", Set.of("AWAITING_APPROVAL"), "RESOLVED", false, e -> { });
    }

    /**
     * Reject the claim.
     * Status: INSPECTION / AWAITING_APPROVAL -> REJECTED.
     */
    @Transactional
    public SalesCaseResponse reject(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-41): add any extra checks this step needs.
        return transition(id, body, "reject", Set.of("INSPECTION", "AWAITING_APPROVAL"), "REJECTED", false, e -> { });
    }

    /**
     * Close the case.
     * Status: RESOLVED / REJECTED -> CLOSED.
     */
    @Transactional
    public SalesCaseResponse close(Long id, ActionRequest body) {
        // TODO(FR-41): add any extra checks this step needs.
        return transition(id, body, "close", Set.of("RESOLVED", "REJECTED"), "CLOSED", false, e -> { });
    }

    /** sales.case_items rows under one cases row. */
    @Transactional(readOnly = true)
    public List<CaseItemResponse> listItems(Long id) {
        load(id);
        return caseItemRepository.findByCaseIdOrderByIdAsc(id).stream().map(CaseItemMapper::toResponse).toList();
    }

    /** Adds one sales.case_items row under a cases row. */
    @Transactional
    public CaseItemResponse addCaseItem(Long id, CaseItemRequest request) {
        load(id);
        // TODO(FR-41): check the parent's status allows new items and apply any business rule.
        CaseItem child = new CaseItem();
        CaseItemMapper.apply(request, child);
        child.setCaseId(id);
        child = caseItemRepository.saveAndFlush(child);
        CaseItemResponse out = CaseItemMapper.toResponse(child);
        audit.record("CREATE", "sales.case_items", child.getId(), null, out);
        return out;
    }

    /** sales.case_inspections rows under one cases row. */
    @Transactional(readOnly = true)
    public List<CaseInspectionResponse> listInspections(Long id) {
        load(id);
        return caseInspectionRepository.findByCaseIdOrderByIdAsc(id).stream().map(CaseInspectionMapper::toResponse).toList();
    }

    /** Adds one sales.case_inspections row under a cases row. */
    @Transactional
    public CaseInspectionResponse addCaseInspection(Long id, CaseInspectionRequest request) {
        load(id);
        // TODO(FR-41): check the parent's status allows new inspections and apply any business rule.
        CaseInspection child = new CaseInspection();
        CaseInspectionMapper.apply(request, child);
        child.setCaseId(id);
        child = caseInspectionRepository.saveAndFlush(child);
        CaseInspectionResponse out = CaseInspectionMapper.toResponse(child);
        audit.record("CREATE", "sales.case_inspections", child.getId(), null, out);
        return out;
    }

    /** sales.case_resolutions rows under one cases row. */
    @Transactional(readOnly = true)
    public List<CaseResolutionResponse> listResolutions(Long id) {
        load(id);
        return caseResolutionRepository.findByCaseIdOrderByIdAsc(id).stream().map(CaseResolutionMapper::toResponse).toList();
    }

    /** Adds one sales.case_resolutions row under a cases row. */
    @Transactional
    public CaseResolutionResponse addCaseResolution(Long id, CaseResolutionRequest request) {
        load(id);
        // TODO(FR-41): check the parent's status allows new resolutions and apply any business rule.
        CaseResolution child = new CaseResolution();
        CaseResolutionMapper.apply(request, child);
        child.setCaseId(id);
        child = caseResolutionRepository.saveAndFlush(child);
        CaseResolutionResponse out = CaseResolutionMapper.toResponse(child);
        audit.record("CREATE", "sales.case_resolutions", child.getId(), null, out);
        return out;
    }

    /** sales.case_messages rows under one cases row. */
    @Transactional(readOnly = true)
    public List<CaseMessageResponse> listMessages(Long id) {
        load(id);
        return caseMessageRepository.findByCaseIdOrderByIdAsc(id).stream().map(CaseMessageMapper::toResponse).toList();
    }

    /** Adds one sales.case_messages row under a cases row. */
    @Transactional
    public CaseMessageResponse addCaseMessage(Long id, CaseMessageRequest request) {
        load(id);
        // TODO(FR-41): check the parent's status allows new messages and apply any business rule.
        CaseMessage child = new CaseMessage();
        CaseMessageMapper.apply(request, child);
        child.setCaseId(id);
        child.setAuthorId(CurrentUser.idOrNull());
        if (child.getSentAt() == null) {
            child.setSentAt(Instant.now());
        }
        child = caseMessageRepository.saveAndFlush(child);
        CaseMessageResponse out = CaseMessageMapper.toResponse(child);
        audit.record("CREATE", "sales.case_messages", child.getId(), null, out);
        return out;
    }
}
