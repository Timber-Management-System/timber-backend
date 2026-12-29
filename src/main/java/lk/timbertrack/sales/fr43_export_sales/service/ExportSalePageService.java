package lk.timbertrack.sales.fr43_export_sales.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.businessrules.br12_export_documents.ExportDocumentsRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.files.FileStorageService;
import lk.timbertrack.core.files.StoredFileResponse;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportPageRequests;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleInput;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleView;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleView.Document;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleView.RevisionRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleView.RevisionSummary;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * FR-43 Export sales as the page uses them (/sales/export-sales): the order, its six-document checklist and the steps
 * DRAFT -> PENDING_DOCS -> (REVISION_REQUIRED -> PENDING_DOCS) -> DOCS_READY -> DISPATCHED, or CANCELLED.
 * <p>
 * The rules are the ones of {@link ExportSaleService}: Sales edits in DRAFT, PENDING_DOCS and (only the checklist's
 * fields and documents) REVISION_REQUIRED; submitting needs the destination, currency, a value of at least 1 and an ETD
 * that is not in the past; BR-12 ({@link ExportDocumentsRule}) is checked on release and again on dispatch; the release
 * is approved by someone other than the person who recorded the order (BR-07). Nothing is deleted (BR-09).
 */
@Service
public class ExportSalePageService {

    public static final String TABLE = "sales.export_sales";
    private static final Set<String> EDITABLE = Set.of("DRAFT", "PENDING_DOCS");
    private static final Set<String> CANCELLABLE = Set.of("DRAFT", "PENDING_DOCS", "REVISION_REQUIRED");
    /** The document checklist, in the order the page shows it: type, issuer, required before dispatch (BR-12). */
    private static final List<DocType> DOC_TYPES = List.of(
            new DocType("EXPORT_PERMIT", "Forest Department", true),
            new DocType("COMMERCIAL_INVOICE", "Timber Co.", true),
            new DocType("PACKING_LIST", "Timber Co.", true),
            new DocType("PHYTOSANITARY", "NPQS", true),
            new DocType("CERTIFICATE_OF_ORIGIN", "Chamber of Commerce", false),
            new DocType("BILL_OF_LADING", "Shipping line", false));
    private static final List<String> FIELDS = List.of("orderDate", "etd", "customerName", "destinationCountry", "incoterm", "container",
            "speciesGrade", "currency", "volumeM3", "totalValue", "note");

    private static final String COLUMNS = """
            SELECT e.id, e.reference, so.order_no, COALESCE(e.customer_name, c.name) AS customer, e.destination, e.incoterm, e.currency,
                   e.species_grade, e.container_no, e.volume_m3, e.total_value, e.order_date, e.etd, e.dispatch_date, e.note, e.status,
                   CAST(e.revision_request AS text) AS revision, CAST(e.last_revision_summary AS text) AS summary, e.decision_reason,
                   e.dispatch_note, e.created_by, e.updated_at, e.version
              FROM sales.export_sales e
              LEFT JOIN sales.customers c ON c.id = e.customer_id
              LEFT JOIN sales.sales_orders so ON so.id = e.order_id
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final ObjectMapper json;
    private final FileStorageService files;

    public ExportSalePageService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, ObjectMapper json,
            FileStorageService files) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.json = json;
        this.files = files;
    }

    /** A stored document file, for the preview and download. */
    public record DocumentFile(Path path, String fileName, String contentType) {
    }

    private record DocType(String type, String issuer, boolean required) {
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Latest change first. Filters: q (reference, customer, destination, container), status. */
    @Transactional(readOnly = true)
    public PageResponse<ExportSaleView> list(PageQuery page, Map<String, String> params) {
        List<String> where = new ArrayList<>();
        where.add("true");
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (has(page.q())) {
            where.add("(e.reference ILIKE :q OR COALESCE(e.customer_name, c.name) ILIKE :q OR e.destination ILIKE :q OR e.container_no ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (has(params.get("status"))) {
            where.add("e.status = :status");
            p.addValue("status", params.get("status").trim().toUpperCase(Locale.ROOT));
        }
        String condition = " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM sales.export_sales e LEFT JOIN sales.customers c ON c.id = e.customer_id"
                + condition, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(COLUMNS + condition + " ORDER BY e.updated_at DESC, e.id DESC LIMIT :limit OFFSET :offset", p,
                (rs, i) -> row(rs));
        return new PageResponse<>(views(rows), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public ExportSaleView get(Long id) {
        return views(List.of(load(id, false))).get(0);
    }

    // ---- Sales: the order ---------------------------------------------------------------------------------------

    @Transactional
    public ExportSaleView create(ExportSaleInput in) {
        String status = in.draft() ? "DRAFT" : "PENDING_DOCS";
        checkDates(in.etd(), null);
        if (!in.draft()) {
            checkSubmittable(in.destinationCountry(), in.currency(), in.totalValue(), in.etd());
        }
        Long me = CurrentUser.idOrNull();
        String reference = references.next("EXP");
        Long id = jdbc.queryForObject("""
                INSERT INTO sales.export_sales (reference, customer_id, customer_name, destination, incoterm, currency, total_value, container_no,
                                                etd, order_date, species_grade, volume_m3, note, status, doc_status, created_by, updated_by)
                VALUES (:reference, :customer, :customerName, :destination, :incoterm, :currency, :total, :container, :etd, :orderDate,
                        :speciesGrade, :volume, :note, :status, 'MISSING', :me, :me)
                RETURNING id
                """, fields(in).addValue("reference", reference).addValue("status", status).addValue("me", me), Long.class);
        for (DocType d : DOC_TYPES) {
            jdbc.update("""
                    INSERT INTO sales.export_documents (export_sale_id, doc_type, issuer, required, status, verification, created_by, updated_by)
                    VALUES (:id, :type, :issuer, :required, :status, 'UNVERIFIED', :me, :me)
                    """, new MapSqlParameterSource("id", id).addValue("type", d.type()).addValue("issuer", d.issuer())
                    .addValue("required", d.required()).addValue("status", d.required() ? "MISSING" : "PENDING").addValue("me", me));
        }
        record(id, "CREATE", Map.of("reference", reference, "status", status));
        return get(id);
    }

    /**
     * Save changes. A draft saved with draft = false is submitted (PENDING_DOCS). During a revision only the checklist's
     * fields may change (409 FIELD_LOCKED lists the others) and the order stays in REVISION_REQUIRED until resubmitted.
     */
    @Transactional
    public ExportSaleView update(Long id, ExportSaleInput in) {
        Row row = load(id, true);
        if ("REVISION_REQUIRED".equals(row.status())) {
            Set<String> allowed = new LinkedHashSet<>(revision(row).allowedFields());
            List<String> locked = changedFields(row, in).stream().filter(f -> !allowed.contains(f)).toList();
            if (!locked.isEmpty()) {
                throw new ApiException(ExportSaleErrorCode.FIELD_LOCKED, "Only the fields on the revision checklist can change: "
                        + String.join(", ", locked) + " cannot", Map.of("fields", locked));
            }
        } else if (!EDITABLE.contains(row.status())) {
            throw notEditable(row);
        }
        String status = "DRAFT".equals(row.status()) && !in.draft() ? "PENDING_DOCS" : row.status();
        checkDates(in.etd(), row.etd());
        if (!"DRAFT".equals(status)) {
            checkSubmittable(in.destinationCountry(), in.currency(), in.totalValue(), in.etd());
        }
        jdbc.update("""
                UPDATE sales.export_sales SET customer_id = :customer, customer_name = :customerName, destination = :destination,
                       incoterm = :incoterm, currency = :currency, total_value = :total, container_no = :container, etd = :etd,
                       order_date = :orderDate, species_grade = :speciesGrade, volume_m3 = :volume, note = :note, status = :status,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, fields(in).addValue("status", status).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        record(id, "UPDATE", Map.of("status", status));
        return get(id);
    }

    /** DRAFT -> PENDING_DOCS (the submit checks) or back to DRAFT. */
    @Transactional
    public ExportSaleView stage(Long id, ExportPageRequests.Stage in) {
        Row row = load(id, true);
        String target = in.orderStatus();
        boolean forward = "DRAFT".equals(row.status()) && "PENDING_DOCS".equals(target);
        boolean back = "PENDING_DOCS".equals(row.status()) && "DRAFT".equals(target);
        if (!forward && !back) {
            throw new ApiException(ExportSaleErrorCode.NOT_EDITABLE, "An order in " + row.status() + " cannot move to " + target,
                    Map.of("status", row.status()));
        }
        if (forward) {
            checkSubmittable(row.destination(), row.currency(), row.totalValue(), row.etd());
        }
        setStatus(id, target);
        record(id, "STAGE", Map.of("from", row.status(), "to", target));
        return get(id);
    }

    // ---- Sales: documents ---------------------------------------------------------------------------------------

    /**
     * Record a document without a stored file (its number and file name only). fileUrl is kept only when it is a
     * lasting http(s) link. The page uploads the file itself through {@link #uploadFile}.
     */
    @Transactional
    public ExportSaleView upload(Long id, String docType, ExportPageRequests.Upload in) {
        Row row = load(id, true);
        DocType type = docType(docType);
        requireDocumentEditable(row, type.type());
        String url = in.fileUrl() != null && in.fileUrl().matches("(?i)^https?://.*") ? in.fileUrl().trim() : null;
        saveDocument(id, type, in.number().trim(), in.fileName().trim(), blankToNull(in.mimeType()), url, null);
        return get(id);
    }

    /**
     * Upload or replace one document with its file (PDF, PNG, JPEG or WEBP, checked by {@link FileStorageService}):
     * READY and waiting for verification. The file is served back only through {@link #documentFile}.
     */
    @Transactional
    public ExportSaleView uploadFile(Long id, String docType, String number, MultipartFile file) throws IOException {
        Row row = load(id, true);
        DocType type = docType(docType);
        requireDocumentEditable(row, type.type());
        if (!has(number) || number.trim().length() > 64) {
            throw new ApiException(ExportSaleErrorCode.INVALID_INPUT, "Enter the document number (at most 64 characters)", Map.of("field", "number"));
        }
        StoredFileResponse stored = files.store(file);
        saveDocument(id, type, number.trim(), stored.originalName(), stored.contentType(), null, stored.id());
        return get(id);
    }

    /** The stored file of one document of this order (so a file is only read through the order it belongs to). */
    @Transactional(readOnly = true)
    public DocumentFile documentFile(Long id, String docType) {
        load(id, false);
        DocType type = docType(docType);
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT d.file_id, COALESCE(d.file_name, f.original_name) AS name, f.content_type
                  FROM sales.export_documents d JOIN admin.files f ON f.id = d.file_id
                 WHERE d.export_sale_id = :id AND d.doc_type = :type AND d.status = 'READY'
                """, new MapSqlParameterSource("id", id).addValue("type", type.type()));
        if (rows.isEmpty()) {
            throw new ApiException(ExportSaleErrorCode.DOCUMENT_NOT_UPLOADED, type.type() + " has no stored file");
        }
        Long fileId = ((Number) rows.get(0).get("file_id")).longValue();
        return new DocumentFile(files.path(fileId), (String) rows.get(0).get("name"), (String) rows.get(0).get("content_type"));
    }

    private void saveDocument(Long id, DocType type, String number, String fileName, String mime, String url, Long fileId) {
        jdbc.update("""
                INSERT INTO sales.export_documents (export_sale_id, doc_type, doc_no, issuer, required, status, verification, file_name, mime_type,
                                                    file_url, file_id, created_by, updated_by)
                VALUES (:id, :type, :number, :issuer, :required, 'READY', 'UNVERIFIED', :fileName, :mime, :url, :fileId, :me, :me)
                ON CONFLICT (export_sale_id, doc_type) DO UPDATE SET doc_no = EXCLUDED.doc_no, status = 'READY', verification = 'UNVERIFIED',
                       defect_note = NULL, verified_at = NULL, verified_by = NULL, file_name = EXCLUDED.file_name, mime_type = EXCLUDED.mime_type,
                       file_url = EXCLUDED.file_url, file_id = EXCLUDED.file_id, updated_at = now(), updated_by = EXCLUDED.updated_by,
                       version = sales.export_documents.version + 1
                """, new MapSqlParameterSource("id", id).addValue("type", type.type()).addValue("number", number)
                .addValue("issuer", type.issuer()).addValue("required", type.required()).addValue("fileName", fileName)
                .addValue("mime", mime).addValue("url", url).addValue("fileId", fileId).addValue("me", CurrentUser.idOrNull()));
        touch(id);
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("document", type.type());
        value.put("number", number);
        value.put("file", fileName);
        value.put("fileId", fileId);
        record(id, "DOCUMENT_UPLOAD", value);
    }

    @Transactional
    public ExportSaleView removeDocument(Long id, String docType) {
        Row row = load(id, true);
        DocType type = docType(docType);
        requireDocumentEditable(row, type.type());
        jdbc.update("""
                UPDATE sales.export_documents SET doc_no = NULL, file_name = NULL, mime_type = NULL, file_url = NULL, file_id = NULL,
                       status = :status, verification = 'UNVERIFIED', defect_note = NULL, verified_at = NULL, verified_by = NULL,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE export_sale_id = :id AND doc_type = :type
                """, new MapSqlParameterSource("id", id).addValue("type", type.type()).addValue("status", type.required() ? "MISSING" : "PENDING")
                .addValue("me", CurrentUser.idOrNull()));
        touch(id);
        record(id, "DOCUMENT_REMOVE", Map.of("document", type.type()));
        return get(id);
    }

    // ---- the verifying authority --------------------------------------------------------------------------------

    @Transactional
    public ExportSaleView verify(Long id, String docType, ExportPageRequests.Verify in) {
        Row row = load(id, true);
        DocType type = docType(docType);
        if (!"PENDING_DOCS".equals(row.status())) {
            throw new ApiException(ExportSaleErrorCode.NOT_VERIFIABLE, "Documents are verified while the order is PENDING_DOCS; it is "
                    + row.status(), Map.of("status", row.status()));
        }
        String note = blankToNull(in.defectNote());
        if ("DEFECTIVE".equals(in.status()) && note == null) {
            throw new ApiException(ExportSaleErrorCode.DEFECT_NOTE_REQUIRED, "Say what is wrong with the document", Map.of("field", "defectNote"));
        }
        String current = jdbc.query("SELECT status FROM sales.export_documents WHERE export_sale_id = :id AND doc_type = :type",
                new MapSqlParameterSource("id", id).addValue("type", type.type()), (rs, i) -> rs.getString(1)).stream().findFirst().orElse(null);
        if (!"READY".equals(current)) {
            throw new ApiException(ExportSaleErrorCode.DOCUMENT_NOT_UPLOADED, type.type() + " has not been uploaded");
        }
        boolean unverified = "UNVERIFIED".equals(in.status());
        jdbc.update("""
                UPDATE sales.export_documents SET verification = :status, defect_note = :note,
                       verified_at = CASE WHEN :unverified THEN NULL ELSE now() END, verified_by = CASE WHEN :unverified THEN NULL ELSE :me END,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE export_sale_id = :id AND doc_type = :type
                """, new MapSqlParameterSource("status", in.status()).addValue("note", "DEFECTIVE".equals(in.status()) ? note : null)
                .addValue("unverified", unverified).addValue("me", CurrentUser.idOrNull()).addValue("id", id).addValue("type", type.type()));
        touch(id);
        record(id, "DOCUMENT_VERIFY", Map.of("document", type.type(), "verification", in.status()));
        return get(id);
    }

    /** Send a PENDING_DOCS order back with a checklist (not a cancellation). Listed uploaded documents become DEFECTIVE. */
    @Transactional
    public ExportSaleView requestRevision(Long id, ExportPageRequests.Revision in) {
        Row row = load(id, true);
        if (!"PENDING_DOCS".equals(row.status())) {
            throw new ApiException(ExportSaleErrorCode.NOT_REVISABLE, "Only an order in PENDING_DOCS can be sent back; it is " + row.status());
        }
        List<String> docTypes = distinct(in.allowedDocTypes());
        List<String> fields = distinct(in.allowedFields());
        if (docTypes.isEmpty() && fields.isEmpty()) {
            throw new ApiException(ExportSaleErrorCode.REVISION_ITEMS_REQUIRED, "Choose at least one document or field to revise");
        }
        docTypes.forEach(this::docType);
        for (String f : fields) {
            if (!FIELDS.contains(f)) {
                throw new ApiException(ExportSaleErrorCode.INVALID_INPUT, "Unknown field " + f, Map.of("field", "allowedFields"));
            }
        }
        String note = in.note().trim();
        Instant now = Instant.now();
        Map<String, String> notes = new LinkedHashMap<>();
        Long me = CurrentUser.idOrNull();
        for (Map<String, Object> doc : jdbc.queryForList("SELECT doc_type, status, verification, defect_note FROM sales.export_documents "
                + "WHERE export_sale_id = :id", new MapSqlParameterSource("id", id))) {
            String type = (String) doc.get("doc_type");
            MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("type", type).addValue("me", me);
            if (!docTypes.contains(type)) {
                if ("DEFECTIVE".equals(doc.get("verification"))) {
                    jdbc.update("""
                            UPDATE sales.export_documents SET verification = 'UNVERIFIED', defect_note = NULL, verified_at = NULL, verified_by = NULL,
                                   updated_at = now(), updated_by = :me, version = version + 1
                             WHERE export_sale_id = :id AND doc_type = :type
                            """, p);
                }
                continue;
            }
            String custom = in.docDefectNotes() == null ? null : blankToNull(in.docDefectNotes().get(type));
            String resolved = custom != null ? custom : doc.get("defect_note") != null ? (String) doc.get("defect_note") : note;
            notes.put(type, resolved);
            jdbc.update("""
                    UPDATE sales.export_documents SET defect_note = :note,
                           verification = CASE WHEN status = 'READY' THEN 'DEFECTIVE' ELSE verification END,
                           verified_at = CASE WHEN status = 'READY' THEN now() ELSE verified_at END,
                           verified_by = CASE WHEN status = 'READY' THEN :me ELSE verified_by END,
                           updated_at = now(), updated_by = :me, version = version + 1
                     WHERE export_sale_id = :id AND doc_type = :type
                    """, p.addValue("note", resolved));
        }
        RevisionRequest request = new RevisionRequest(note, docTypes, fields, notes.isEmpty() ? null : notes, now);
        jdbc.update("""
                UPDATE sales.export_sales SET status = 'REVISION_REQUIRED', revision_request = CAST(:request AS jsonb), last_revision_summary = NULL,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("request", write(request)).addValue("me", me).addValue("id", id));
        record(id, "REQUEST_REVISION", Map.of("note", note, "documents", docTypes, "fields", fields));
        return get(id);
    }

    /** Sales sends the revised order back for verification once every listed document is replaced. */
    @Transactional
    public ExportSaleView resubmit(Long id) {
        Row row = load(id, true);
        if (!"REVISION_REQUIRED".equals(row.status())) {
            throw new ApiException(ExportSaleErrorCode.NOT_IN_REVISION, "The order is " + row.status() + ", not in revision");
        }
        RevisionRequest request = revision(row);
        List<String> pending = documents(List.of(id)).getOrDefault(id, List.of()).stream()
                .filter(d -> request.allowedDocTypes().contains(d.type()) && (!"READY".equals(d.status())
                        || "DEFECTIVE".equals(d.verificationStatus())))
                .map(Document::type).toList();
        if (!pending.isEmpty()) {
            throw new ApiException(ExportSaleErrorCode.REVISION_DOCS_PENDING, "Replace these documents first: " + String.join(", ", pending),
                    Map.of("docTypes", pending));
        }
        RevisionSummary summary = new RevisionSummary(request.note(), request.allowedDocTypes(), request.allowedFields(), Instant.now());
        jdbc.update("""
                UPDATE sales.export_sales SET status = 'PENDING_DOCS', revision_request = NULL, last_revision_summary = CAST(:summary AS jsonb),
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("summary", write(summary)).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        record(id, "RESUBMIT", Map.of("status", "PENDING_DOCS"));
        return get(id);
    }

    /** Release for dispatch: BR-12 (every required document VERIFIED, none DEFECTIVE) and BR-07 (not your own order). */
    @Transactional
    public ExportSaleView approve(Long id, ExportPageRequests.Decision in) {
        Row row = load(id, true);
        if (!"PENDING_DOCS".equals(row.status())) {
            throw new ApiException(ExportSaleErrorCode.ALREADY_DECIDED, "The order is " + row.status() + "; only PENDING_DOCS can be released");
        }
        checkDocuments(id);
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(row.createdBy(), me);
        jdbc.update("""
                UPDATE sales.export_sales SET status = 'DOCS_READY', doc_status = 'APPROVED', approved_by = :me, approved_at = now(),
                       decision_reason = :reason, revision_request = NULL, last_revision_summary = NULL,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("me", me).addValue("reason", in == null ? null : blankToNull(in.reason())).addValue("id", id));
        record(id, "APPROVE", Map.of("status", "DOCS_READY"));
        return get(id);
    }

    /** Reject (cancel) with a reason (BR-09: the order stays, CANCELLED). */
    @Transactional
    public ExportSaleView reject(Long id, ExportPageRequests.Decision in) {
        Row row = load(id, true);
        String reason = in == null ? null : blankToNull(in.reason());
        if (reason == null) {
            throw new ApiException(ExportSaleErrorCode.REASON_REQUIRED, "Give the reason for rejecting the order", Map.of("field", "reason"));
        }
        if (!CANCELLABLE.contains(row.status())) {
            throw new ApiException(ExportSaleErrorCode.ALREADY_DECIDED, "The order is " + row.status() + " and can no longer be cancelled");
        }
        jdbc.update("""
                UPDATE sales.export_sales SET status = 'CANCELLED', decision_reason = :reason, revision_request = NULL, last_revision_summary = NULL,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("reason", reason).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        record(id, "REJECT", Map.of("status", "CANCELLED", "reason", reason));
        return get(id);
    }

    // ---- Transport ----------------------------------------------------------------------------------------------

    /** The container leaves: DOCS_READY -> DISPATCHED, BR-12 again, not before the order date. */
    @Transactional
    public ExportSaleView dispatch(Long id, ExportPageRequests.Dispatch in) {
        Row row = load(id, true);
        if (!"DOCS_READY".equals(row.status())) {
            throw new ApiException(ExportSaleErrorCode.NOT_DISPATCHABLE, "The order is " + row.status() + "; only DOCS_READY can be dispatched");
        }
        if (row.orderDate() != null && in.dispatchDate().isBefore(row.orderDate())) {
            throw new ApiException(ExportSaleErrorCode.DISPATCH_BEFORE_ORDER, "The dispatch date is before the order date " + row.orderDate(),
                    Map.of("field", "dispatchDate"));
        }
        checkDocuments(id);
        jdbc.update("""
                UPDATE sales.export_sales SET status = 'DISPATCHED', dispatch_date = :date, dispatch_note = :note, updated_at = now(),
                       updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("date", in.dispatchDate()).addValue("note", blankToNull(in.note()))
                .addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        record(id, "DISPATCH", Map.of("status", "DISPATCHED", "dispatchDate", in.dispatchDate().toString()));
        return get(id);
    }

    // ---- checks -------------------------------------------------------------------------------------------------

    private void checkSubmittable(String destination, String currency, BigDecimal total, LocalDate etd) {
        if (!has(destination)) {
            throw incomplete("destinationCountry", "The destination is needed to submit for document clearance");
        }
        if (!has(currency)) {
            throw incomplete("currency", "The currency is needed to submit for document clearance");
        }
        if (total == null || total.compareTo(BigDecimal.ONE) < 0) {
            throw incomplete("totalValue", "A total value of at least 1 is needed to submit for document clearance");
        }
        if (etd == null) {
            throw incomplete("etd", "The ETD is needed to submit for document clearance");
        }
    }

    /** The ETD is not in the past (a stored past ETD may stay as it is). */
    private static void checkDates(LocalDate etd, LocalDate current) {
        if (etd != null && etd.isBefore(CompanyClock.today()) && !etd.equals(current)) {
            throw new ApiException(ExportSaleErrorCode.INVALID_INPUT, "The ETD cannot be before today (" + CompanyClock.today() + ")",
                    Map.of("field", "etd"));
        }
    }

    private void checkDocuments(Long id) {
        List<Document> docs = documents(List.of(id)).getOrDefault(id, List.of());
        ExportDocumentsRule.check(docs.stream().filter(d -> "READY".equals(d.status()))
                .map(d -> new ExportDocumentsRule.DocumentState(d.type(), d.verificationStatus())).toList());
        List<String> defective = docs.stream().filter(d -> "DEFECTIVE".equals(d.verificationStatus())).map(Document::type).toList();
        if (!defective.isEmpty()) {
            throw new ApiException(ExportSaleErrorCode.DEFECTIVE_DOCUMENTS, "These documents are marked defective: " + String.join(", ", defective),
                    Map.of("docTypes", defective));
        }
    }

    private void requireDocumentEditable(Row row, String type) {
        if (EDITABLE.contains(row.status())) {
            return;
        }
        if ("REVISION_REQUIRED".equals(row.status())) {
            if (revision(row).allowedDocTypes().contains(type)) {
                return;
            }
            throw new ApiException(ExportSaleErrorCode.DOCUMENT_LOCKED, type + " is not on the revision checklist");
        }
        throw notEditable(row);
    }

    private static ApiException notEditable(Row row) {
        return new ApiException(ExportSaleErrorCode.NOT_EDITABLE, "An order in " + row.status() + " can no longer be changed",
                Map.of("status", row.status()));
    }

    private static ApiException incomplete(String field, String message) {
        return new ApiException(ExportSaleErrorCode.INCOMPLETE, message, Map.of("field", field));
    }

    private DocType docType(String type) {
        String t = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        return DOC_TYPES.stream().filter(d -> d.type().equals(t)).findFirst().orElseThrow(() ->
                new ApiException(ExportSaleErrorCode.UNKNOWN_DOCUMENT, "Unknown export document " + type));
    }

    /** The form fields that differ from the stored order. */
    private static List<String> changedFields(Row row, ExportSaleInput in) {
        List<String> changed = new ArrayList<>();
        compare(changed, "orderDate", row.orderDate(), in.orderDate());
        compare(changed, "etd", row.etd(), in.etd());
        compare(changed, "customerName", text(row.customer()), text(in.customerName()));
        compare(changed, "destinationCountry", text(row.destination()), text(in.destinationCountry()));
        compare(changed, "incoterm", text(row.incoterm()), text(in.incoterm()));
        compare(changed, "container", text(row.container()), text(in.container()));
        compare(changed, "speciesGrade", text(row.speciesGrade()), text(in.speciesGrade()));
        compare(changed, "currency", text(row.currency()), text(in.currency()));
        compareNumber(changed, "volumeM3", row.volume(), in.volumeM3());
        compareNumber(changed, "totalValue", row.totalValue(), in.totalValue());
        compare(changed, "note", text(row.note()), text(in.note()));
        return changed;
    }

    private static void compare(List<String> changed, String field, Object a, Object b) {
        if (!Objects.equals(a, b)) {
            changed.add(field);
        }
    }

    private static void compareNumber(List<String> changed, String field, BigDecimal a, BigDecimal b) {
        if (a == null ? b != null : b == null || a.compareTo(b) != 0) {
            changed.add(field);
        }
    }

    // ---- loading ------------------------------------------------------------------------------------------------

    private record Row(Long id, String reference, String orderNo, String customer, String destination, String incoterm, String currency,
            String speciesGrade, String container, BigDecimal volume, BigDecimal totalValue, LocalDate orderDate, LocalDate etd,
            LocalDate dispatchDate, String note, String status, String revision, String summary, String decisionReason, String dispatchNote,
            Long createdBy, Instant updatedAt, Long version) {
    }

    private Row load(Long id, boolean lock) {
        List<Row> rows = jdbc.query(COLUMNS + " WHERE e.id = :id" + (lock ? " FOR UPDATE OF e" : ""), new MapSqlParameterSource("id", id),
                (rs, i) -> row(rs));
        if (rows.isEmpty()) {
            throw new ApiException(ExportSaleErrorCode.NOT_FOUND, "Export sale " + id + " was not found");
        }
        return rows.get(0);
    }

    private List<ExportSaleView> views(List<Row> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, List<Document>> docs = documents(rows.stream().map(Row::id).toList());
        List<ExportSaleView> out = new ArrayList<>();
        for (Row r : rows) {
            List<Document> list = docs.getOrDefault(r.id(), List.of());
            out.add(new ExportSaleView(String.valueOf(r.id()), r.reference(), r.orderNo() != null ? r.orderNo() : "SO-" + r.reference(),
                    text(r.customer()), text(r.destination()), text(r.incoterm()), r.currency(), text(r.speciesGrade()), text(r.container()),
                    r.volume(), r.totalValue(), r.orderDate(), r.etd(), r.dispatchDate(), r.note(), r.status(), documentStatus(list),
                    r.revision() == null ? null : read(r.revision(), RevisionRequest.class),
                    r.summary() == null ? null : read(r.summary(), RevisionSummary.class), list, r.decisionReason(), r.dispatchNote(),
                    r.updatedAt(), r.version()));
        }
        return out;
    }

    /** The checklist of each order: its stored rows, with any of the six types it lacks shown as not uploaded. */
    private Map<Long, List<Document>> documents(List<Long> ids) {
        Map<Long, Map<String, Document>> stored = new LinkedHashMap<>();
        jdbc.query("""
                SELECT export_sale_id, doc_type, doc_no, issuer, file_name, mime_type, file_url, file_id, status, verification, defect_note,
                       verified_at, required
                  FROM sales.export_documents WHERE export_sale_id IN (:ids) ORDER BY id
                """, new MapSqlParameterSource("ids", ids), rs -> {
                    String type = rs.getString("doc_type");
                    stored.computeIfAbsent(rs.getLong("export_sale_id"), k -> new LinkedHashMap<>()).put(type, new Document(type,
                            rs.getString("doc_no"), rs.getString("issuer"), rs.getString("file_name"), rs.getString("mime_type"),
                            rs.getString("file_url"), rs.getString("status"), rs.getString("verification") == null ? "UNVERIFIED"
                                    : rs.getString("verification"), rs.getString("defect_note"), instant(rs.getTimestamp("verified_at")),
                            rs.getBoolean("required"), "BILL_OF_LADING".equals(type) ? Boolean.TRUE : null,
                            rs.getObject("file_id") != null ? Boolean.TRUE : null));
                });
        Map<Long, List<Document>> out = new LinkedHashMap<>();
        for (Long id : ids) {
            Map<String, Document> mine = stored.getOrDefault(id, Map.of());
            List<Document> list = new ArrayList<>();
            for (DocType d : DOC_TYPES) {
                list.add(mine.getOrDefault(d.type(), new Document(d.type(), null, d.issuer(), null, null, null, d.required() ? "MISSING" : "PENDING",
                        "UNVERIFIED", null, null, d.required(), "BILL_OF_LADING".equals(d.type()) ? Boolean.TRUE : null, null)));
            }
            mine.values().stream().filter(doc -> DOC_TYPES.stream().noneMatch(d -> d.type().equals(doc.type()))).forEach(list::add);
            out.put(id, list);
        }
        return out;
    }

    /** BR-12 summary, as the page computes it. */
    static String documentStatus(List<Document> documents) {
        List<Document> required = documents.stream().filter(Document::requiredBeforeDispatch).toList();
        if (required.stream().anyMatch(d -> "MISSING".equals(d.status()))) {
            return "MISSING";
        }
        if (required.stream().anyMatch(d -> !"READY".equals(d.status()) || !"VERIFIED".equals(d.verificationStatus()))
                || documents.stream().anyMatch(d -> "DEFECTIVE".equals(d.verificationStatus()))) {
            return "PENDING";
        }
        return "APPROVED";
    }

    private RevisionRequest revision(Row row) {
        RevisionRequest r = row.revision() == null ? null : read(row.revision(), RevisionRequest.class);
        return r == null ? new RevisionRequest("", List.of(), List.of(), null, null)
                : new RevisionRequest(r.note(), r.allowedDocTypes() == null ? List.of() : r.allowedDocTypes(),
                        r.allowedFields() == null ? List.of() : r.allowedFields(), r.docDefectNotes(), r.requestedAt());
    }

    private MapSqlParameterSource fields(ExportSaleInput in) {
        String name = in.customerName().trim();
        Long customer = jdbc.query("SELECT id FROM sales.customers WHERE lower(name) = lower(:name) ORDER BY id LIMIT 1",
                new MapSqlParameterSource("name", name), (rs, i) -> rs.getLong(1)).stream().findFirst().orElse(null);
        return new MapSqlParameterSource("customer", customer).addValue("customerName", name)
                .addValue("destination", blankToNull(in.destinationCountry())).addValue("incoterm", blankToNull(in.incoterm()))
                .addValue("currency", blankToNull(in.currency())).addValue("total", in.totalValue()).addValue("container", blankToNull(in.container()))
                .addValue("etd", in.etd()).addValue("orderDate", in.orderDate()).addValue("speciesGrade", blankToNull(in.speciesGrade()))
                .addValue("volume", in.volumeM3()).addValue("note", blankToNull(in.note()));
    }

    /** Keeps the owner's doc_status column in step with the checklist. */
    private void touch(Long id) {
        String status = documentStatus(documents(List.of(id)).getOrDefault(id, List.of()));
        jdbc.update("""
                UPDATE sales.export_sales SET doc_status = :status, updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :id
                """, new MapSqlParameterSource("status", status).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
    }

    private void setStatus(Long id, String status) {
        jdbc.update("UPDATE sales.export_sales SET status = :status, updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :id",
                new MapSqlParameterSource("status", status).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
    }

    private void record(Long id, String action, Map<String, Object> value) {
        audit.record(action, TABLE, id, null, value);
    }

    private static Row row(ResultSet rs) throws SQLException {
        return new Row(rs.getLong("id"), rs.getString("reference"), rs.getString("order_no"), rs.getString("customer"), rs.getString("destination"),
                rs.getString("incoterm"), rs.getString("currency") == null ? null : rs.getString("currency").trim(), rs.getString("species_grade"),
                rs.getString("container_no"), rs.getBigDecimal("volume_m3"), rs.getBigDecimal("total_value"),
                rs.getObject("order_date", LocalDate.class), rs.getObject("etd", LocalDate.class), rs.getObject("dispatch_date", LocalDate.class),
                rs.getString("note"), rs.getString("status"), rs.getString("revision"), rs.getString("summary"), rs.getString("decision_reason"),
                rs.getString("dispatch_note"), (Long) rs.getObject("created_by"), instant(rs.getTimestamp("updated_at")), rs.getLong("version"));
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private <T> T read(String value, Class<T> type) {
        try {
            return json.readValue(value, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<String> distinct(List<String> values) {
        return values == null ? List.of() : values.stream().filter(ExportSalePageService::has).map(String::trim).distinct().toList();
    }

    private static Instant instant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static boolean has(String value) {
        return value != null && !value.isBlank();
    }
}
