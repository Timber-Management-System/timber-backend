package lk.timbertrack.sales.fr41_returns_complaints.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CreditNoteRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CreditNoteResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CreditNote;
import lk.timbertrack.sales.fr41_returns_complaints.repository.CreditNoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-41 Returns and complaints: business logic for sales.credit_notes.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class CreditNoteService extends CrudService<CreditNote, CreditNoteRequest, CreditNoteResponse> {

    private static final Set<String> FILTERS = Set.of("creditNoteNo", "invoiceId", "caseId", "reason", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "creditNoteNo", "invoiceId", "caseId", "amount", "reason", "status", "approvedBy");
    private static final Set<String> SEARCH = Set.of("creditNoteNo");

    private final ReferenceGenerator references;

    public CreditNoteService(CreditNoteRepository repository, AuditService audit, ReferenceGenerator references) {
        super(repository, audit);
        this.references = references;
    }

    @Override
    protected String auditName() {
        return "sales.credit_notes";
    }

    @Override
    protected CreditNote newEntity() {
        return new CreditNote();
    }

    @Override
    protected void apply(CreditNoteRequest request, CreditNote entity) {
        CreditNoteMapper.apply(request, entity);
    }

    @Override
    protected CreditNoteResponse toResponse(CreditNote entity) {
        return CreditNoteMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(CreditNoteRequest request) {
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
    protected void beforeCreate(CreditNote e, CreditNoteRequest r) {
        // TODO(FR-41): add business checks for a new row here (see README.md in this folder).
        if (e.getCreditNoteNo() == null) {
            e.setCreditNoteNo(references.next("CN"));
        }
    }

    @Override
    protected void beforeUpdate(CreditNote e, CreditNoteRequest r) {
        // TODO(FR-41): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Send for approval.
     * Status: DRAFT -> SUBMITTED.
     */
    @Transactional
    public CreditNoteResponse submit(Long id, ActionRequest body) {
        // TODO(FR-41): add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("DRAFT"), "SUBMITTED", false, e -> { });
    }

    /**
     * Approve the credit note. BR-07 maker-checker.
     * Status: SUBMITTED -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public CreditNoteResponse approve(Long id, ActionRequest body) {
        // TODO(FR-41): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("SUBMITTED"), "APPROVED", true, e -> { });
    }

    /**
     * Void (BR-09: never delete).
     * Status: DRAFT / SUBMITTED -> VOID.
     */
    @Transactional
    public CreditNoteResponse voidRecord(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-41): call BR-09 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "void", Set.of("DRAFT", "SUBMITTED"), "VOID", false, e -> { });
    }

}
