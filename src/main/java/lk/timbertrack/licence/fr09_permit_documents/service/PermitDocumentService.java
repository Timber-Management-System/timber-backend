package lk.timbertrack.licence.fr09_permit_documents.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.files.FileStorageService;
import lk.timbertrack.core.files.StoredFileResponse;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.ComplianceReportRequest;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.LinkablePermitView;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentView;
import org.apache.tika.Tika;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * FR-09 permit documents and compliance reports (screens S-02.7, S-18.5).
 * <ul>
 *   <li>Scans of licences and permits are uploaded against the record they belong to; an expired or closed record takes
 *       no new uploads (BR-06). The browser's SHA-256 must match the stored bytes (tamper evidence).</li>
 *   <li>Someone other than the uploader verifies or rejects it (BR-07). A wrong scan is replaced by a new revision; the
 *       old one stays, marked superseded (BR-09). Nothing is deleted; everything is kept 7 years and a legal hold can be
 *       placed for an audit.</li>
 *   <li>A compliance report is a PDF of the verified documents uploaded in a period, every row traceable to its permit.</li>
 * </ul>
 */
@Service
public class PermitDocumentService {

    public static final String TABLE = "licence.permit_documents";
    public static final int RETENTION_YEARS = 7;
    private static final Set<String> UPLOAD_CATEGORIES = Set.of("COMPANY_LICENCE", "FELLING_PERMIT", "TRANSPORT_PERMIT");
    private static final Set<String> DOCUMENT_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    private static final String COLUMNS = """
            SELECT d.id, d.doc_no, d.title, d.file_id, f.original_name, COALESCE(d.size_bytes, f.size_bytes, 0) AS size_bytes, d.format,
                   d.category, d.linked_reference, d.linked_note, d.linked_count, d.included_ids::text AS included, d.period_from, d.period_to,
                   d.uploaded_at, d.uploaded_by, uu.full_name AS uploaded_by_name, d.status, d.retain_until, d.note, d.decision_reason,
                   d.doc_revision, r.doc_no AS replaces_no, s.doc_no AS superseded_no, d.superseded_by_id, f.sha256, d.legal_hold,
                   d.legal_hold_reason, hu.full_name AS hold_by_name, d.legal_hold_at, d.version AS row_version
              FROM licence.permit_documents d
              LEFT JOIN admin.files f ON f.id = d.file_id
              LEFT JOIN auth.users uu ON uu.id = d.uploaded_by
              LEFT JOIN auth.users hu ON hu.id = d.legal_hold_by
              LEFT JOIN licence.permit_documents r ON r.id = d.replaces_id
              LEFT JOIN licence.permit_documents s ON s.id = d.superseded_by_id
            """;

    /** Every record a document can belong to. expired: BR-06 (past its date, or no longer in force). */
    private static final String LINKABLE = """
            SELECT 'COMPANY_LICENCE' AS category, l.id, l.licence_no AS ref, COALESCE(l.issuing_authority, l.licence_type) AS note, l.expires_on,
                   (l.status <> 'ACTIVE' OR l.expires_on < :today) AS expired
              FROM licence.company_licences l
            UNION ALL
            SELECT 'FELLING_PERMIT', p.id, p.permit_no,
                   concat_ws(' · ', COALESCE(s.name, s.site_code), CASE WHEN p.total_quota_m3 IS NOT NULL THEN rtrim(to_char(p.total_quota_m3, 'FM999999990.###'), '.') || ' m³' END),
                   p.expires_on, (p.status IN ('EXPIRED', 'REJECTED', 'CLOSED') OR p.expires_on < :today)
              FROM licence.felling_permits p LEFT JOIN site.sites s ON s.id = p.site_id
             WHERE p.status <> 'DRAFT'
            UNION ALL
            SELECT 'TRANSPORT_PERMIT', t.id, t.permit_no, 'Under ' || fp.permit_no, t.valid_to,
                   (t.status IN ('EXPIRED', 'REJECTED', 'CANCELLED') OR t.valid_to < :today)
              FROM licence.transport_permits t JOIN licence.felling_permits fp ON fp.id = t.felling_permit_id
             WHERE t.status <> 'DRAFT'
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final FileStorageService files;
    private final ReferenceGenerator references;
    private final ComplianceReportPdf reportPdf;
    private final ObjectMapper objectMapper;
    private final Tika tika = new Tika();

    public PermitDocumentService(NamedParameterJdbcTemplate jdbc, AuditService audit, FileStorageService files, ReferenceGenerator references,
            ComplianceReportPdf reportPdf, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.files = files;
        this.references = references;
        this.reportPdf = reportPdf;
        this.objectMapper = objectMapper;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Filters: q (doc number, title, file, linked record, sha256), category, status, format, linkedRef. Newest first. */
    @Transactional(readOnly = true)
    public PageResponse<PermitDocumentView> list(PageQuery page, String category, String status, String format, String linkedRef) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>(List.of("TRUE"));
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(d.doc_no ILIKE :q OR d.title ILIKE :q OR f.original_name ILIKE :q OR d.linked_reference ILIKE :q OR f.sha256 ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        filter(where, p, "d.category", "category", category);
        filter(where, p, "d.status", "status", status);
        filter(where, p, "d.format", "format", format);
        if (linkedRef != null && !linkedRef.isBlank()) {
            where.add("upper(d.linked_reference) = upper(:linked)");
            p.addValue("linked", linkedRef.trim());
        }
        String filter = " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM licence.permit_documents d LEFT JOIN admin.files f ON f.id = d.file_id" + filter,
                p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<PermitDocumentView> rows = jdbc.query(COLUMNS + filter + " ORDER BY d.uploaded_at DESC, d.id DESC LIMIT :limit OFFSET :offset", p,
                (rs, i) -> view(rs));
        return new PageResponse<>(rows.stream().map(this::withAudit).toList(), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public PermitDocumentView get(Long id) {
        return withAudit(load(id));
    }

    @Transactional(readOnly = true)
    public List<LinkablePermitView> linkablePermits() {
        return jdbc.query(LINKABLE + " ORDER BY category, ref", new MapSqlParameterSource("today", CompanyClock.today()),
                (rs, i) -> new LinkablePermitView(rs.getString("ref"), rs.getString("category"), rs.getString("note"), rs.getBoolean("expired"),
                        rs.getObject("expires_on", LocalDate.class)));
    }

    /** The stored file, for download. A compliance report download is logged (DOWNLOADED). */
    @Transactional
    public FileDownload file(Long id) {
        PermitDocumentView doc = load(id);
        Long fileId = jdbc.queryForObject("SELECT file_id FROM licence.permit_documents WHERE id = :id", new MapSqlParameterSource("id", id), Long.class);
        if (fileId == null) {
            throw new ApiException(PlatformErrorCode.NOT_FOUND, "Document " + doc.docId() + " has no file");
        }
        if ("COMPLIANCE_REPORT".equals(doc.category())) {
            trail(id, doc.docId(), "DOWNLOADED", null, null);
        }
        return new FileDownload(files.get(fileId), files.path(fileId));
    }

    public record FileDownload(StoredFileResponse meta, Path path) {
    }

    // ---- uploading ----------------------------------------------------------------------------------------------

    @Transactional
    public PermitDocumentView upload(MultipartFile file, String category, String linkedRef, String title, String note, Long replacesId,
            String checksumSha256) {
        if (category == null || !UPLOAD_CATEGORIES.contains(category.trim())) {
            throw invalid("category", "Pick the kind of document: company licence, felling permit or transport permit");
        }
        String normalizedCategory = category.trim();
        if (title == null || title.isBlank() || title.trim().length() > 200) {
            throw invalid("title", "Enter a title of at most 200 characters");
        }
        if (note != null && note.length() > 1000) {
            throw invalid("note", "Enter a note of at most 1000 characters");
        }
        Linked linked = linked(normalizedCategory, linkedRef);
        if (linked.expired()) {
            throw new ApiException(PermitDocumentErrorCode.BR06_PERMIT_EXPIRED, linked.ref() + " is expired or no longer in force: no new uploads (BR-06)");
        }
        Replaced replaced = replacesId == null ? null : replaced(replacesId, normalizedCategory, linked.ref());
        if (file == null || file.isEmpty()) {
            throw new ApiException(PermitDocumentErrorCode.INVALID_FILE, "Choose a PDF, JPEG or PNG file");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(PlatformErrorCode.INTERNAL_ERROR, "The file could not be read");
        }
        String detectedType = tika.detect(bytes, file.getOriginalFilename());
        if (!DOCUMENT_TYPES.contains(detectedType)) {
            throw new ApiException(PermitDocumentErrorCode.INVALID_FILE, "Documents are PDF, JPEG or PNG files");
        }
        String actualSha = sha256(bytes);
        if (checksumSha256 != null && !checksumSha256.isBlank() && !checksumSha256.trim().equalsIgnoreCase(actualSha)) {
            throw new ApiException(PermitDocumentErrorCode.CHECKSUM_MISMATCH, "The file changed on the way: its SHA-256 does not match. Upload it again.");
        }
        StoredFileResponse stored;
        try {
            stored = files.store(file);
        } catch (IOException ex) {
            throw new ApiException(PlatformErrorCode.INTERNAL_ERROR, "The file could not be saved");
        }
        Long me = CurrentUser.idOrNull();
        LocalDate today = CompanyClock.today();
        String docNo = references.next("DOC");
        Long id = jdbc.queryForObject("""
                INSERT INTO licence.permit_documents (permit_kind, permit_id, file_id, doc_type, doc_no, title, category, format, size_bytes,
                    linked_reference, linked_note, expires_on, status, uploaded_by, uploaded_at, retain_until, doc_revision, replaces_id, note,
                    created_by, updated_by)
                VALUES (:category, :permit, :file, :category, :no, :title, :category, :format, :size, :ref, :linkedNote, :expiresOn, 'PENDING_REVIEW',
                    :me, now(), :retain, :revision, :replaces, :note, :me, :me)
                RETURNING id
                """, new MapSqlParameterSource("category", normalizedCategory).addValue("permit", linked.id()).addValue("file", stored.id())
                .addValue("no", docNo).addValue("title", title.trim())
                .addValue("format", "application/pdf".equals(stored.contentType()) ? "PDF" : "IMAGE").addValue("size", stored.sizeBytes())
                .addValue("ref", linked.ref()).addValue("linkedNote", linked.note()).addValue("expiresOn", linked.expiresOn()).addValue("me", me)
                .addValue("retain", today.plusYears(RETENTION_YEARS)).addValue("revision", replaced == null ? 1 : replaced.revision() + 1)
                .addValue("replaces", replacesId).addValue("note", blankToNull(note)), Long.class);
        if (replaced != null) {
            jdbc.update("UPDATE licence.permit_documents SET superseded_by_id = :new, updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :old",
                    new MapSqlParameterSource("new", id).addValue("old", replacesId).addValue("me", me));
            trail(replacesId, replaced.docNo(), "ADJUSTED", docNo, null);
            trail(id, docNo, "UPLOADED", replaced.docNo() + (blankToNull(note) == null ? "" : " - " + note.trim()), null);
        } else {
            trail(id, docNo, "UPLOADED", blankToNull(note), null);
        }
        return get(id);
    }

    // ---- review -------------------------------------------------------------------------------------------------

    @Transactional
    public PermitDocumentView decide(Long id, boolean verify, String reason) {
        return decide(id, verify, reason, null);
    }

    /** BR-07: someone other than the uploader verifies (locks it in the archive) or rejects it (kept, never deleted). */
    @Transactional
    public PermitDocumentView decide(Long id, boolean verify, String reason, Long expectedVersion) {
        LockedDoc doc = lockDoc(id);
        checkVersion(expectedVersion, doc.rowVersion());
        if (!"PENDING_REVIEW".equals(doc.status())) {
            throw new ApiException(PermitDocumentErrorCode.ALREADY_DECIDED, "Document " + doc.docNo() + " is already " + doc.status().toLowerCase(Locale.ROOT));
        }
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(doc.uploadedBy(), me);
        if (!verify && (reason == null || reason.isBlank())) {
            throw new ApiException(PermitDocumentErrorCode.REASON_REQUIRED, "Say why the document is rejected");
        }
        String trimmed = blankToNull(reason);
        jdbc.update("""
                UPDATE licence.permit_documents SET status = :status, decision_reason = :reason, verified_by = :me, verified_at = now(),
                       updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :id
                """, new MapSqlParameterSource("status", verify ? "VERIFIED" : "REJECTED").addValue("reason", trimmed)
                .addValue("me", me).addValue("id", id));
        trail(id, doc.docNo(), verify ? "VERIFIED" : "REJECTED", trimmed, trimmed);
        return get(id);
    }

    @Transactional
    public PermitDocumentView legalHold(Long id, boolean active, String reason) {
        return legalHold(id, active, reason, null);
    }

    /** BR-09 legal hold: freezes the document for an audit or investigation. Placing and releasing both need a reason. */
    @Transactional
    public PermitDocumentView legalHold(Long id, boolean active, String reason, Long expectedVersion) {
        LockedDoc doc = lockDoc(id);
        checkVersion(expectedVersion, doc.rowVersion());
        if (reason == null || reason.isBlank()) {
            throw new ApiException(PermitDocumentErrorCode.REASON_REQUIRED, "Give the reason for the legal hold");
        }
        Long me = CurrentUser.requireId();
        String trimmed = reason.trim();
        jdbc.update("""
                UPDATE licence.permit_documents SET legal_hold = :active, legal_hold_reason = :reason, legal_hold_by = :me, legal_hold_at = now(),
                       updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :id
                """, new MapSqlParameterSource("active", active).addValue("reason", trimmed).addValue("me", me).addValue("id", id));
        trail(id, doc.docNo(), active ? "LEGAL_HOLD_PLACED" : "LEGAL_HOLD_RELEASED", trimmed, trimmed);
        return get(id);
    }

    // ---- compliance reports -------------------------------------------------------------------------------------

    /** A PDF of the latest verified revision of every document uploaded in the period (Colombo days), within the scope. */
    @Transactional
    public PermitDocumentView generateReport(ComplianceReportRequest in) {
        if (in.periodTo().isBefore(in.periodFrom())) {
            throw invalid("periodTo", "The period must end on or after its first day");
        }
        String scope = in.scope() == null ? "ALL" : in.scope();
        List<PermitDocumentView> included = jdbc.query(COLUMNS + """
                 WHERE d.category <> 'COMPLIANCE_REPORT' AND d.status = 'VERIFIED' AND d.superseded_by_id IS NULL
                   AND (CAST(:scope AS text) = 'ALL' OR d.category = CAST(:scope AS text))
                   AND CAST(d.uploaded_at AT TIME ZONE 'Asia/Colombo' AS date) BETWEEN :from AND :to
                 ORDER BY d.linked_reference, d.doc_no
                """, new MapSqlParameterSource("scope", scope).addValue("from", in.periodFrom()).addValue("to", in.periodTo()), (rs, i) -> view(rs))
                .stream()
                .map(this::withAudit)
                .toList();
        String fileName = "Compliance_Report_" + in.periodFrom() + "_" + in.periodTo() + ".pdf";
        String title = "Compliance report " + in.periodFrom() + " - " + in.periodTo();
        String docNo = references.next("DOC");
        Instant now = Instant.now();
        StoredFileResponse stored;
        try {
            byte[] pdf = reportPdf.build(docNo, title, scope, in.periodFrom(), in.periodTo(), included, now);
            stored = files.storeGenerated(fileName, pdf);
        } catch (IOException ex) {
            throw new ApiException(PlatformErrorCode.INTERNAL_ERROR, "The report could not be saved");
        }
        Long me = CurrentUser.idOrNull();
        List<Long> ids = included.stream().map(d -> Long.valueOf(d.id())).toList();
        long linkedCount = included.stream().map(PermitDocumentView::linkedRef).distinct().count();
        Long id = jdbc.queryForObject("""
                INSERT INTO licence.permit_documents (file_id, doc_type, doc_no, title, category, format, size_bytes, linked_reference, status,
                    uploaded_by, uploaded_at, retain_until, doc_revision, period_from, period_to, included_ids, linked_count, created_by, updated_by)
                VALUES (:file, 'COMPLIANCE_REPORT', :no, :title, 'COMPLIANCE_REPORT', 'PDF', :size, '', 'REGULATOR_READY', :me, now(), :retain, 1,
                    :from, :to, CAST(:ids AS jsonb), :linked, :me, :me)
                RETURNING id
                """, new MapSqlParameterSource("file", stored.id()).addValue("no", docNo).addValue("title", title).addValue("size", stored.sizeBytes())
                .addValue("me", me).addValue("retain", CompanyClock.today().plusYears(RETENTION_YEARS)).addValue("from", in.periodFrom())
                .addValue("to", in.periodTo()).addValue("ids", json(ids)).addValue("linked", (int) linkedCount), Long.class);
        trail(id, docNo, "GENERATED", included.size() + " documents, scope " + scope, null);
        return get(id);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private record Linked(Long id, String ref, String note, boolean expired, LocalDate expiresOn) {
    }

    private record Replaced(String docNo, int revision) {
    }

    private record LockedDoc(Long id, String docNo, String status, Long uploadedBy, long rowVersion) {
    }

    private LockedDoc lockDoc(Long id) {
        return jdbc.query("""
                SELECT id, doc_no, status, uploaded_by, version
                  FROM licence.permit_documents
                 WHERE id = :id
                 FOR UPDATE
                """, new MapSqlParameterSource("id", id),
                (rs, i) -> new LockedDoc(rs.getLong("id"), rs.getString("doc_no"), rs.getString("status"),
                        rs.getObject("uploaded_by", Long.class), rs.getLong("version")))
                .stream().findFirst()
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Document " + id + " was not found"));
    }

    private static void checkVersion(Long expected, long actual) {
        if (expected != null && expected != actual) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This document was changed by someone else. Reload it and try again.");
        }
    }

    private Linked linked(String category, String ref) {
        if (ref == null || ref.isBlank()) {
            throw invalid("linkedRef", "Pick the licence or permit the document belongs to");
        }
        return jdbc.query("SELECT * FROM (" + LINKABLE + ") x WHERE x.category = :category AND upper(x.ref) = upper(:ref)",
                new MapSqlParameterSource("today", CompanyClock.today()).addValue("category", category).addValue("ref", ref.trim()),
                (rs, i) -> new Linked(rs.getLong("id"), rs.getString("ref"), rs.getString("note"), rs.getBoolean("expired"),
                        rs.getObject("expires_on", LocalDate.class))).stream().findFirst()
                .orElseThrow(() -> invalid("linkedRef", ref.trim() + " is not a recorded " + category.toLowerCase(Locale.ROOT).replace('_', ' ')));
    }

    /** Only the latest revision of an uploaded document, for the same record, can be replaced. */
    private Replaced replaced(Long replacesId, String category, String ref) {
        return jdbc.query("""
                SELECT doc_no, doc_revision, category, linked_reference, superseded_by_id
                  FROM licence.permit_documents
                 WHERE id = :id
                 FOR UPDATE
                """, new MapSqlParameterSource("id", replacesId), (rs, i) -> {
            if (rs.getObject("superseded_by_id") != null || !category.equals(rs.getString("category"))
                    || !ref.equalsIgnoreCase(rs.getString("linked_reference"))) {
                throw new ApiException(PermitDocumentErrorCode.NOT_REPLACEABLE,
                        "Only the latest revision of a document of the same licence or permit can be replaced");
            }
            return new Replaced(rs.getString("doc_no"), rs.getInt("doc_revision"));
        }).stream().findFirst().orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Document " + replacesId + " was not found"));
    }

    private PermitDocumentView load(Long id) {
        return jdbc.query(COLUMNS + " WHERE d.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs)).stream().findFirst()
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Document " + id + " was not found"));
    }

    private PermitDocumentView view(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        List<String> included = null;
        if (rs.getString("included") != null) {
            included = new ArrayList<>();
            for (JsonNode n : tree(rs.getString("included"))) {
                included.add(n.asText());
            }
        }
        boolean hold = rs.getBoolean("legal_hold");
        PermitDocumentView.LegalHold legalHold = rs.getString("legal_hold_reason") == null ? null
                : new PermitDocumentView.LegalHold(hold, rs.getString("legal_hold_reason"), rs.getString("hold_by_name"),
                        rs.getTimestamp("legal_hold_at") == null ? null : rs.getTimestamp("legal_hold_at").toInstant());
        return new PermitDocumentView(String.valueOf(id), rs.getString("doc_no"), rs.getString("title"), rs.getString("original_name"),
                rs.getLong("size_bytes"), rs.getString("format"),
                rs.getObject("file_id") == null ? null : ApiPaths.V1 + "/licence-permit/permit-documents/" + id + "/file", rs.getString("category"),
                rs.getString("linked_reference") == null ? "" : rs.getString("linked_reference"), rs.getString("linked_note"),
                rs.getObject("linked_count", Integer.class), included, rs.getObject("period_from", LocalDate.class),
                rs.getObject("period_to", LocalDate.class), rs.getTimestamp("uploaded_at").toInstant(),
                rs.getString("uploaded_by_name") == null ? "System" : rs.getString("uploaded_by_name"), rs.getString("status"),
                rs.getObject("retain_until", LocalDate.class), rs.getString("note"), rs.getString("decision_reason"), rs.getInt("doc_revision"),
                rs.getString("replaces_no"), rs.getString("superseded_no"), rs.getString("sha256") == null ? "" : rs.getString("sha256").trim(),
                legalHold, List.of());
    }

    private PermitDocumentView withAudit(PermitDocumentView d) {
        List<PermitDocumentView.AuditEntry> entries = jdbc.query("""
                SELECT a.at, a.action, a.new_value::text AS nv, u.full_name
                  FROM admin.audit_log a LEFT JOIN auth.users u ON u.id = a.user_id
                 WHERE a.entity_type = :table AND a.entity_id = :id ORDER BY a.at, a.id
                """, new MapSqlParameterSource("table", TABLE).addValue("id", Long.valueOf(d.id())),
                (rs, i) -> new PermitDocumentView.AuditEntry(rs.getTimestamp("at").toInstant(), rs.getString("action"),
                        rs.getString("full_name") == null ? "System" : rs.getString("full_name"), tree(rs.getString("nv")).path("note").asText(null)));
        return new PermitDocumentView(d.id(), d.docId(), d.title(), d.fileName(), d.fileSize(), d.format(), d.fileUrl(), d.category(), d.linkedRef(),
                d.linkedNote(), d.linkedCount(), d.includedDocIds(), d.periodFrom(), d.periodTo(), d.uploadedAt(), d.uploadedBy(), d.status(),
                d.retainUntil(), d.note(), d.decisionReason(), d.version(), d.replacesDocId(), d.supersededByDocId(), d.checksumSha256(),
                d.legalHold(), entries);
    }

    private void trail(Long id, String docNo, String action, String note, String reason) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("docNo", docNo);
        value.put("note", note);
        if (reason != null) {
            value.put("reason", reason);
        }
        audit.record(action, TABLE, id, null, value);
    }

    private static void filter(List<String> where, MapSqlParameterSource p, String column, String name, String value) {
        if (value != null && !value.isBlank() && !"ALL".equalsIgnoreCase(value)) {
            where.add(column + " = :" + name);
            p.addValue(name, value.trim().toUpperCase(Locale.ROOT));
        }
    }

    private static ApiException invalid(String field, String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, field + ": " + message);
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private JsonNode tree(String json) {
        try {
            return json == null ? objectMapper.createObjectNode() : objectMapper.readTree(json);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
