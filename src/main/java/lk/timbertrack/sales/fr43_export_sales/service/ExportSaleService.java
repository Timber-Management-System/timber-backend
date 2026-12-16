package lk.timbertrack.sales.fr43_export_sales.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import lk.timbertrack.businessrules.br12_export_documents.ExportDocumentsRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.time.CompanyClock;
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

    private static final Set<String> FILTERS = Set.of(
        "reference", "orderId", "customerId", "destination", "incoterm",
        "currency", "containerNo", "etd", "status", "docStatus");
    private static final Set<String> SORTS = Set.of(
        "id", "createdAt", "updatedAt", "reference", "orderId", "customerId",
        "destination", "incoterm", "currency", "totalValue", "containerNo",
        "etd", "status", "docStatus");
    private static final Set<String> SEARCH = Set.of("reference", "destination", "containerNo");
    private static final Set<String> EDITABLE_STATUSES = Set.of("DRAFT", "PENDING_DOCS", "REVISION_REQUIRED");
    private static final Set<String> ALLOWED_CURRENCIES = Set.of("USD", "EUR", "GBP", "AUD", "LKR");
    private static final Set<String> ALLOWED_DOC_STATUSES = Set.of("MISSING", "PENDING", "APPROVED");
    private static final Set<String> ALLOWED_VERIFICATIONS = Set.of("UNVERIFIED", "VERIFIED", "DEFECTIVE");

    private final ReferenceGenerator references;
    private final ExportDocumentRepository exportDocumentRepository;

    public ExportSaleService(
        ExportSaleRepository repository,
        AuditService audit,
        ReferenceGenerator references,
        ExportDocumentRepository exportDocumentRepository) {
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
        if (e.getReference() == null) {
            e.setReference(references.next("EXP"));
        }
        if (e.getDocStatus() == null) {
            e.setDocStatus("MISSING");
        }
        validateFields(e, r);
    }

    @Override
    protected void beforeUpdate(ExportSale e, ExportSaleRequest r) {
        if (!EDITABLE_STATUSES.contains(e.getStatus())) {
            throw new ApiException(
                PlatformErrorCode.INVALID_STATUS,
                "Export sale cannot be updated when status is " + e.getStatus()
                    + ". Allowed in: DRAFT, PENDING_DOCS, REVISION_REQUIRED.");
        }
        validateFields(e, r);
    }

    private void validateFields(ExportSale e, ExportSaleRequest r) {
        if (e.getCurrency() != null) {
            String normalized = e.getCurrency().trim().toUpperCase(Locale.ROOT);
            if (!ALLOWED_CURRENCIES.contains(normalized)) {
                throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Unsupported currency: " + e.getCurrency() + ". Allowed: USD, EUR, GBP, AUD, LKR.");
            }
            e.setCurrency(normalized);
        }
        if (e.getDocStatus() != null) {
            String normalized = e.getDocStatus().trim().toUpperCase(Locale.ROOT);
            if (!ALLOWED_DOC_STATUSES.contains(normalized)) {
                throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Unsupported docStatus: " + e.getDocStatus() + ". Allowed: MISSING, PENDING, APPROVED.");
            }
            e.setDocStatus(normalized);
        }
        if (e.getTotalValue() != null && e.getTotalValue().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(
                PlatformErrorCode.VALIDATION_FAILED,
                "totalValue must be at least 1 when provided.");
        }
        if (r.etd() != null && r.etd().isBefore(CompanyClock.today())) {
            throw new ApiException(
                PlatformErrorCode.VALIDATION_FAILED,
                "etd cannot be earlier than today (" + CompanyClock.today() + ").");
        }
    }

    /**
     * Send the documents for checking.
     * Status: DRAFT / REVISION_REQUIRED -> PENDING_DOCS.
     */
    @Transactional
    public ExportSaleResponse submitDocs(Long id, ActionRequest body) {
        return transition(id, body, "submit-docs", Set.of("DRAFT", "REVISION_REQUIRED"), "PENDING_DOCS", false, e -> {
            if (e.getDestination() == null || e.getDestination().isBlank()) {
                throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "destination is required before submitting for document check.");
            }
            if (e.getCurrency() == null || e.getCurrency().isBlank()) {
                throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "currency is required before submitting for document check.");
            }
            if (e.getTotalValue() == null || e.getTotalValue().compareTo(BigDecimal.ONE) < 0) {
                throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "totalValue must be at least 1 before submitting for document check.");
            }
            if (e.getEtd() == null) {
                throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "etd is required before submitting for document check.");
            }
            if (e.getEtd().isBefore(CompanyClock.today())) {
                throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "etd cannot be earlier than today (" + CompanyClock.today() + ").");
            }
            List<ExportDocument> docs = exportDocumentRepository.findByExportSaleIdOrderByIdAsc(id);
            e.setDocStatus(docs.isEmpty() ? "MISSING" : "PENDING");
        });
    }

    /**
     * BR-12: every required export document is VERIFIED.
     * Status: PENDING_DOCS -> DOCS_READY.
     */
    @Transactional
    public ExportSaleResponse docsReady(Long id, ActionRequest body) {
        return transition(id, body, "docs-ready", Set.of("PENDING_DOCS"), "DOCS_READY", false, e -> {
            checkExportDocuments(id);
            e.setDocStatus("APPROVED");
        });
    }

    /**
     * Send back for corrections.
     * Status: PENDING_DOCS -> REVISION_REQUIRED.
     */
    @Transactional
    public ExportSaleResponse requestRevision(Long id, ActionRequest body) {
        requireReason(body);
        return transition(id, body, "request-revision", Set.of("PENDING_DOCS"), "REVISION_REQUIRED", false, e -> {
            if ("APPROVED".equals(e.getDocStatus())) {
                e.setDocStatus("PENDING");
            }
        });
    }

    /**
     * Ship the container. BR-12 again before leaving.
     * Status: DOCS_READY -> DISPATCHED.
     */
    @Transactional
    public ExportSaleResponse dispatch(Long id, ActionRequest body) {
        return transition(id, body, "dispatch", Set.of("DOCS_READY"), "DISPATCHED", false, e -> {
            checkExportDocuments(id);
            e.setDocStatus("APPROVED");
        });
    }

    /**
     * Cancel the export sale.
     * Status: DRAFT / PENDING_DOCS / REVISION_REQUIRED -> CANCELLED.
     */
    @Transactional
    public ExportSaleResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        return transition(id, body, "cancel", Set.of("DRAFT", "PENDING_DOCS", "REVISION_REQUIRED"), "CANCELLED", false, e -> {
        });
    }

    /**
     * sales.export_documents rows under one export_sales row.
     */
    @Transactional(readOnly = true)
    public List<ExportDocumentResponse> listDocuments(Long id) {
        load(id);
        return exportDocumentRepository.findByExportSaleIdOrderByIdAsc(id).stream()
            .map(ExportDocumentMapper::toResponse)
            .toList();
    }

    /**
     * Adds one sales.export_documents row under an export_sales row.
     */
    @Transactional
    public ExportDocumentResponse addExportDocument(Long id, ExportDocumentRequest request) {
        ExportSale parent = load(id);
        if (!EDITABLE_STATUSES.contains(parent.getStatus())) {
            throw new ApiException(
                PlatformErrorCode.INVALID_STATUS,
                "Cannot add documents when export sale status is " + parent.getStatus()
                    + ". Allowed in: DRAFT, PENDING_DOCS, REVISION_REQUIRED.");
        }
        ExportDocument child = new ExportDocument();
        ExportDocumentMapper.apply(request, child);
        validateDocumentFields(child);
        child.setExportSaleId(id);
        child = exportDocumentRepository.saveAndFlush(child);
        ExportDocumentResponse out = ExportDocumentMapper.toResponse(child);
        audit.record("CREATE", "sales.export_documents", child.getId(), null, out);
        return out;
    }

    private void checkExportDocuments(Long id) {
        List<ExportDocumentsRule.DocumentState> documents = exportDocumentRepository
            .findByExportSaleIdOrderByIdAsc(id)
            .stream()
            .map(doc -> new ExportDocumentsRule.DocumentState(doc.getDocType(), doc.getVerification()))
            .toList();
        ExportDocumentsRule.check(documents);
    }

    private void validateDocumentFields(ExportDocument doc) {
        if (doc.getDocType() == null || doc.getDocType().isBlank()) {
            throw new ApiException(
                PlatformErrorCode.VALIDATION_FAILED,
                "docType is required.");
        }
        doc.setDocType(doc.getDocType().trim().toUpperCase(Locale.ROOT));

        if (doc.getRequired() == null) {
            doc.setRequired(Boolean.TRUE);
        }

        String verification = doc.getVerification() == null || doc.getVerification().isBlank()
            ? "UNVERIFIED"
            : doc.getVerification().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_VERIFICATIONS.contains(verification)) {
            throw new ApiException(
                PlatformErrorCode.VALIDATION_FAILED,
                "Unsupported verification status: " + doc.getVerification()
                    + ". Allowed: UNVERIFIED, VERIFIED, DEFECTIVE.");
        }
        doc.setVerification(verification);

        String defectNote = doc.getDefectNote() == null ? null : doc.getDefectNote().trim();
        if (defectNote != null && defectNote.isEmpty()) {
            defectNote = null;
        }
        doc.setDefectNote(defectNote);
        if ("DEFECTIVE".equals(verification) && defectNote == null) {
            throw new ApiException(
                PlatformErrorCode.VALIDATION_FAILED,
                "defectNote is required when verification is DEFECTIVE.");
        }
    }
}
