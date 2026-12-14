package lk.timbertrack.sales.fr43_export_sales.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentResponse;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleResponse;
import lk.timbertrack.sales.fr43_export_sales.domain.ExportDocument;
import lk.timbertrack.sales.fr43_export_sales.domain.ExportSale;
import lk.timbertrack.sales.fr43_export_sales.repository.ExportDocumentRepository;
import lk.timbertrack.sales.fr43_export_sales.repository.ExportSaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-43 Export sales: business logic for sales.export_sales.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ExportSaleService extends CrudService<ExportSale, ExportSaleRequest, ExportSaleResponse> {

    private static final Set<String> FILTERS = Set.of("reference", "orderId", "customerId", "destination", "incoterm", "currency", "containerNo", "etd", "status", "docStatus");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "reference", "orderId", "customerId", "destination", "incoterm", "currency", "totalValue", "containerNo", "etd", "status", "docStatus");
    private static final Set<String> SEARCH = Set.of("reference", "destination", "containerNo");

    private final ReferenceGenerator references;
    private final ExportDocumentRepository exportDocumentRepository;

    public ExportSaleService(ExportSaleRepository repository, AuditService audit, ReferenceGenerator references, ExportDocumentRepository exportDocumentRepository) {
        super(repository, audit);
        this.references = references;
        this.exportDocumentRepository = exportDocumentRepository;
    }

    @Override
    protected String auditName() {
        return "sales.export_sales";
    }

    @Override
    protected ExportSale newEntity() {
        return new ExportSale();
    }

    @Override
    protected void apply(ExportSaleRequest request, ExportSale entity) {
        ExportSaleMapper.apply(request, entity);
    }

    @Override
    protected ExportSaleResponse toResponse(ExportSale entity) {
        return ExportSaleMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ExportSaleRequest request) {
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
    protected void beforeCreate(ExportSale e, ExportSaleRequest r) {
        // TODO(FR-43): add business checks for a new row here (see README.md in this folder).
        if (e.getReference() == null) {
            e.setReference(references.next("EXP"));
        }
    }

    @Override
    protected void beforeUpdate(ExportSale e, ExportSaleRequest r) {
        // TODO(FR-43): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Send the documents for checking.
     * Status: DRAFT / REVISION_REQUIRED -> PENDING_DOCS.
     */
    @Transactional
    public ExportSaleResponse submitDocs(Long id, ActionRequest body) {
        // TODO(FR-43): add any extra checks this step needs.
        return transition(id, body, "submit-docs", Set.of("DRAFT", "REVISION_REQUIRED"), "PENDING_DOCS", false, e -> { });
    }

    /**
     * BR-12: every required export document is VERIFIED.
     * Status: PENDING_DOCS -> DOCS_READY.
     */
    @Transactional
    public ExportSaleResponse docsReady(Long id, ActionRequest body) {
        // TODO(FR-43): call BR-12 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "docs-ready", Set.of("PENDING_DOCS"), "DOCS_READY", false, e -> { });
    }

    /**
     * Send back for corrections.
     * Status: PENDING_DOCS -> REVISION_REQUIRED.
     */
    @Transactional
    public ExportSaleResponse requestRevision(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-43): add any extra checks this step needs.
        return transition(id, body, "request-revision", Set.of("PENDING_DOCS"), "REVISION_REQUIRED", false, e -> { });
    }

    /**
     * Ship the container. BR-12 again before leaving.
     * Status: DOCS_READY -> DISPATCHED.
     */
    @Transactional
    public ExportSaleResponse dispatch(Long id, ActionRequest body) {
        // TODO(FR-43): call BR-12 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "dispatch", Set.of("DOCS_READY"), "DISPATCHED", false, e -> { });
    }

    /**
     * Cancel the export sale.
     * Status: DRAFT / PENDING_DOCS / REVISION_REQUIRED -> CANCELLED.
     */
    @Transactional
    public ExportSaleResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-43): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("DRAFT", "PENDING_DOCS", "REVISION_REQUIRED"), "CANCELLED", false, e -> { });
    }

    /** sales.export_documents rows under one export_sales row. */
    @Transactional(readOnly = true)
    public List<ExportDocumentResponse> listDocuments(Long id) {
        load(id);
        return exportDocumentRepository.findByExportSaleIdOrderByIdAsc(id).stream().map(ExportDocumentMapper::toResponse).toList();
    }

    /** Adds one sales.export_documents row under a export_sales row. */
    @Transactional
    public ExportDocumentResponse addExportDocument(Long id, ExportDocumentRequest request) {
        load(id);
        // TODO(FR-43): check the parent's status allows new documents and apply any business rule.
        ExportDocument child = new ExportDocument();
        ExportDocumentMapper.apply(request, child);
        child.setExportSaleId(id);
        child = exportDocumentRepository.saveAndFlush(child);
        ExportDocumentResponse out = ExportDocumentMapper.toResponse(child);
        audit.record("CREATE", "sales.export_documents", child.getId(), null, out);
        return out;
    }
}
