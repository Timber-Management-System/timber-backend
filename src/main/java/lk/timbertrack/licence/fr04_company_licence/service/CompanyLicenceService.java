package lk.timbertrack.licence.fr04_company_licence.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.businessrules.br06_expired_licence_block.ExpiredLicenceBlockRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.files.FileStorageService;
import lk.timbertrack.core.files.StoredFileResponse;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceInput;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceSummaryResponse;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceView;
import lk.timbertrack.licence.fr04_company_licence.api.dto.RenewRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * FR-04 company licences. Never deleted, never silently edited: a correction needs a reason and keeps the old and
 * new values, a renewal keeps the previous period (FR-04.3, FR-04.4, BR-09). The history shown on screen comes from
 * the audit log. Other modules check a licence through {@link #ref} and {@link #requireValidFor} (BR-06).
 */
@Service
public class CompanyLicenceService {

    /** A licence as other modules need it. */
    public record LicenceRef(Long id, String licenceNumber, String licenceType, String status, LocalDate issueDate, LocalDate expiryDate) {
    }

    /** Same window as FR-07's first alert. */
    public static final int EXPIRING_SOON_DAYS = 30;
    public static final long MAX_DOCUMENT_BYTES = 5L * 1024 * 1024;
    private static final Set<String> DOCUMENT_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    private static final String COLUMNS = """
            SELECT l.id, l.licence_no, l.licence_type, l.issuing_authority, l.issued_on, l.expires_on, l.status, l.notes,
                   l.updated_at, l.version
              FROM licence.company_licences l
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final FileStorageService files;
    private final ObjectMapper objectMapper;

    public CompanyLicenceService(NamedParameterJdbcTemplate jdbc, AuditService audit, FileStorageService files, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.files = files;
        this.objectMapper = objectMapper;
    }

    /** FR-04.1. Filters: q (number, authority), type, status = active | expiring-soon | expired. */
    @Transactional(readOnly = true)
    public PageResponse<LicenceView> list(PageQuery page, String type, String status) {
        MapSqlParameterSource p = new MapSqlParameterSource("today", CompanyClock.today()).addValue("soon", EXPIRING_SOON_DAYS);
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(l.licence_no ILIKE :q OR l.issuing_authority ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (type != null && !type.isBlank()) {
            where.add("l.licence_type = :type");
            p.addValue("type", type.trim());
        }
        if ("expired".equals(status)) {
            where.add("l.expires_on < :today");
        } else if ("expiring-soon".equals(status)) {
            where.add("l.expires_on >= :today AND l.expires_on <= CAST(:today AS date) + :soon");
        } else if ("active".equals(status)) {
            where.add("l.expires_on > CAST(:today AS date) + :soon");
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM licence.company_licences l" + filter, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<LicenceView> rows = jdbc.query(COLUMNS + filter + " ORDER BY l.expires_on, l.id LIMIT :limit OFFSET :offset", p,
                (rs, i) -> base(rs));
        return new PageResponse<>(rows.stream().map(this::withDetails).toList(), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public LicenceSummaryResponse summary() {
        return jdbc.queryForObject("""
                SELECT count(*) AS total,
                       count(*) FILTER (WHERE expires_on > CAST(:today AS date) + :soon) AS active,
                       count(*) FILTER (WHERE expires_on >= :today AND expires_on <= CAST(:today AS date) + :soon) AS soon,
                       count(*) FILTER (WHERE expires_on < :today) AS expired
                  FROM licence.company_licences
                """, new MapSqlParameterSource("today", CompanyClock.today()).addValue("soon", EXPIRING_SOON_DAYS),
                (rs, i) -> new LicenceSummaryResponse(rs.getLong("total"), rs.getLong("active"), rs.getLong("soon"), rs.getLong("expired")));
    }

    @Transactional(readOnly = true)
    public LicenceView get(Long id) {
        return withDetails(loadBase(id));
    }

    /** FR-04.2: number unique, expiry after issue. */
    @Transactional
    public LicenceView create(LicenceInput in) {
        checkDates(in.issueDate(), in.expiryDate());
        checkUnique(in.licenceNumber(), null);
        Long me = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, holder_name, issued_on, expires_on,
                                                      status, notes, created_by, updated_by)
                VALUES (:no, :type, :authority, NULL, :issued, :expires, 'ACTIVE', :notes, :me, :me) RETURNING id
                """, params(in).addValue("me", me), Long.class);
        Map<String, Object> created = fields(in);
        audit.record("CREATE", "licence.company_licences", id, null, created);
        return get(id);
    }

    /**
     * FR-04.3: a correction needs a reason; old and new values are kept (BR-09).
     */
    @Transactional
    public LicenceView correct(Long id, LicenceInput in) {

        requireReason(in.reason());

        LicenceView before = loadBase(id);

        // Validate the version supplied by the client
        if (in.version() != null && in.version() != before.version()) {
            throw new ApiException(
                    PlatformErrorCode.VERSION_CONFLICT,
                    "This licence was changed by someone else. Reload it and try again.");
        }

        checkDates(in.issueDate(), in.expiryDate());
        checkUnique(in.licenceNumber(), id);

        List<LicenceView.FieldChange> changes = diff(before, in);

        if (changes.isEmpty()) {
            throw new ApiException(
                    LicenceErrorCode.NO_CHANGES,
                    "Nothing was changed");
        }

        // Atomically validate the version and update the licence
        int updated = jdbc.update("""
                UPDATE licence.company_licences
                   SET licence_no = :no,
                       licence_type = :type,
                       issuing_authority = :authority,
                       issued_on = :issued,
                       expires_on = :expires,
                       notes = :notes,
                       updated_at = now(),
                       updated_by = :me,
                       version = version + 1
                 WHERE id = :id
                   AND version = :expectedVersion
                """,
                params(in)
                        .addValue("me", CurrentUser.idOrNull())
                        .addValue("id", id)
                        .addValue("expectedVersion", before.version()));

        // Reject concurrent modifications
        if (updated == 0) {
            throw new ApiException(
                    PlatformErrorCode.VERSION_CONFLICT,
                    "This licence was changed by someone else. Reload it and try again.");
        }

        // Record history only after a successful update
        record("CORRECT", id, in.reason().trim(), changes, null);

        return get(id);
    }
    /** FR-04.4: a new period that ends after the current one; the old period stays in the history. */
    @Transactional
    public LicenceView renew(Long id, RenewRequest in) {
        LicenceView before = loadBase(id);
        checkDates(in.issueDate(), in.expiryDate());
        if (!in.expiryDate().isAfter(before.expiryDate())) {
            throw new ApiException(LicenceErrorCode.RENEWAL_NOT_LATER, "The new expiry date must be after " + before.expiryDate());
        }
        jdbc.update("""
                UPDATE licence.company_licences
                   SET issued_on = :issued, expires_on = :expires, status = 'ACTIVE', updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("issued", in.issueDate()).addValue("expires", in.expiryDate())
                .addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        List<LicenceView.FieldChange> changes = List.of(
                new LicenceView.FieldChange("issueDate", String.valueOf(before.issueDate()), String.valueOf(in.issueDate())),
                new LicenceView.FieldChange("expiryDate", String.valueOf(before.expiryDate()), String.valueOf(in.expiryDate())));
        record("RENEW", id, in.reason() == null || in.reason().isBlank() ? null : in.reason().trim(), changes, null);
        return get(id);
    }

    /** FR-04.5: PDF, JPEG or PNG, at most 5 MB. */
    @Transactional
    public LicenceView addDocument(Long id, MultipartFile file) {
        loadBase(id);
        if (file == null || file.isEmpty() || file.getSize() > MAX_DOCUMENT_BYTES) {
            throw new ApiException(LicenceErrorCode.INVALID_FILE, "Upload a PDF, JPEG or PNG file of at most 5 MB");
        }
        StoredFileResponse stored;
        try {
            stored = files.store(file);
        } catch (IOException ex) {
            throw new ApiException(PlatformErrorCode.INTERNAL_ERROR, "The file could not be saved");
        }
        if (!DOCUMENT_TYPES.contains(stored.contentType())) {
            throw new ApiException(LicenceErrorCode.INVALID_FILE, "Upload a PDF, JPEG or PNG file of at most 5 MB");
        }
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                INSERT INTO licence.licence_documents (licence_id, file_id, doc_type, uploaded_at, created_by, updated_by)
                VALUES (:id, :file, 'LICENCE', now(), :me, :me)
                """, new MapSqlParameterSource("id", id).addValue("file", stored.id()).addValue("me", me));
        jdbc.update("UPDATE licence.company_licences SET updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :id",
                new MapSqlParameterSource("id", id).addValue("me", me));
        record("DOCUMENT", id, null, List.of(), stored.originalName());
        return get(id);
    }

    @Transactional(readOnly = true)
    public List<LicenceView.Document> documents(Long id) {
        loadBase(id);
        return documentsOf(id);
    }

    // ---- for other modules -------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<LicenceRef> ref(Long id) {
        return jdbc.query("SELECT id, licence_no, licence_type, status, issued_on, expires_on FROM licence.company_licences WHERE id = :id",
                new MapSqlParameterSource("id", id), (rs, i) -> ref(rs)).stream().findFirst();
    }

    @Transactional(readOnly = true)
    public Optional<LicenceRef> byNumber(String licenceNumber) {
        return jdbc.query("SELECT id, licence_no, licence_type, status, issued_on, expires_on FROM licence.company_licences "
                + "WHERE lower(licence_no) = lower(:no)", new MapSqlParameterSource("no", licenceNumber == null ? "" : licenceNumber.trim()),
                (rs, i) -> ref(rs)).stream().findFirst();
    }

    /** Licences that are valid today, for drop-downs (FR-05.2). */
    @Transactional(readOnly = true)
    public List<LicenceRef> validToday() {
        return jdbc.query("SELECT id, licence_no, licence_type, status, issued_on, expires_on FROM licence.company_licences "
                + "WHERE status = 'ACTIVE' AND expires_on >= :today ORDER BY licence_no", new MapSqlParameterSource("today", CompanyClock.today()),
                (rs, i) -> ref(rs));
    }

    /**
     * BR-06: the licence must be ACTIVE, not expired today, and (when {@code until} is given) valid through that date.
     * Throws PERMIT_NOT_VALID otherwise.
     */
    @Transactional(readOnly = true)
    public LicenceRef requireValidFor(Long licenceId, LocalDate until) {
        LicenceRef licence = ref(licenceId).orElseThrow(() -> new ApiException(LicenceErrorCode.LICENCE_NOT_FOUND,
                "Company licence " + licenceId + " was not found"));
        ExpiredLicenceBlockRule.check("Company licence " + licence.licenceNumber(), licence.status(), licence.expiryDate(),
                CompanyClock.today());
        if (until != null && licence.expiryDate() != null && licence.expiryDate().isBefore(until)) {
            ExpiredLicenceBlockRule.check("Company licence " + licence.licenceNumber() + " (it expires before " + until + ")",
                    licence.status(), licence.expiryDate(), until);
        }
        return licence;
    }

    // ---------------------------------------------------------------------------------------------------------

    private LicenceView loadBase(Long id) {
        return jdbc.query(COLUMNS + " WHERE l.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> base(rs)).stream().findFirst()
                .orElseThrow(() -> new ApiException(LicenceErrorCode.LICENCE_NOT_FOUND, "Company licence " + id + " was not found"));
    }

    private LicenceView base(ResultSet rs) throws SQLException {
        LocalDate expiry = rs.getObject("expires_on", LocalDate.class);
        LocalDate today = CompanyClock.today();
        long daysLeft = expiry == null ? 0 : ChronoUnit.DAYS.between(today, expiry);
        String status = expiry == null || daysLeft < 0 ? "expired" : daysLeft <= EXPIRING_SOON_DAYS ? "expiring-soon" : "active";
        return new LicenceView(String.valueOf(rs.getLong("id")), rs.getString("licence_no"), rs.getString("licence_type"),
                rs.getString("issuing_authority"), rs.getObject("issued_on", LocalDate.class), expiry, status, daysLeft, List.of(),
                rs.getString("notes"), List.of(), rs.getTimestamp("updated_at").toInstant(), rs.getLong("version"));
    }

    private LicenceView withDetails(LicenceView v) {
        Long id = Long.valueOf(v.id());
        return new LicenceView(v.id(), v.licenceNumber(), v.licenceType(), v.issuingAuthority(), v.issueDate(), v.expiryDate(), v.status(),
                v.daysLeft(), documentsOf(id), v.remarks(), history(id), v.updatedAt(), v.version());
    }

    private List<LicenceView.Document> documentsOf(Long id) {
        return jdbc.query("""
                SELECT d.id, d.file_id, d.uploaded_at, f.original_name, f.size_bytes, u.full_name
                  FROM licence.licence_documents d
                  LEFT JOIN admin.files f ON f.id = d.file_id
                  LEFT JOIN auth.users u ON u.id = d.created_by
                 WHERE d.licence_id = :id ORDER BY d.uploaded_at DESC, d.id DESC
                """, new MapSqlParameterSource("id", id), (rs, i) -> new LicenceView.Document(String.valueOf(rs.getLong("id")),
                rs.getString("original_name"), rs.getLong("size_bytes"), rs.getTimestamp("uploaded_at").toInstant(),
                rs.getString("full_name") == null ? "System" : rs.getString("full_name"),
                rs.getObject("file_id") == null ? null : String.valueOf(rs.getLong("file_id"))));
    }

    /** History from the audit log, oldest first. */
    private List<LicenceView.Change> history(Long id) {
        return jdbc.query("""
                SELECT a.at, a.action, a.new_value::text AS nv, u.full_name
                  FROM admin.audit_log a LEFT JOIN auth.users u ON u.id = a.user_id
                 WHERE a.entity_type = 'licence.company_licences' AND a.entity_id = :id
                   AND a.action IN ('CREATE', 'CORRECT', 'RENEW', 'DOCUMENT')
                 ORDER BY a.at, a.id
                """, new MapSqlParameterSource("id", id), (rs, i) -> change(rs));
    }

    private LicenceView.Change change(ResultSet rs) throws SQLException {
        String kind = switch (rs.getString("action")) {
            case "CREATE" -> "CREATED";
            case "CORRECT" -> "CORRECTED";
            case "RENEW" -> "RENEWED";
            default -> "DOCUMENT";
        };
        JsonNode nv;
        try {
            nv = rs.getString("nv") == null ? objectMapper.createObjectNode() : objectMapper.readTree(rs.getString("nv"));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
        List<LicenceView.FieldChange> changes = new ArrayList<>();
        for (JsonNode c : nv.path("changes")) {
            changes.add(new LicenceView.FieldChange(c.path("field").asText(), c.path("from").asText(null), c.path("to").asText(null)));
        }
        return new LicenceView.Change(rs.getTimestamp("at").toInstant(), rs.getString("full_name") == null ? "System" : rs.getString("full_name"),
                kind, nv.path("reason").asText(null), changes.isEmpty() ? null : changes, nv.path("fileName").asText(null));
    }

    private void record(String action, Long id, String reason, List<LicenceView.FieldChange> changes, String fileName) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("reason", reason);
        value.put("changes", changes);
        value.put("fileName", fileName);
        audit.record(action, "licence.company_licences", id, null, value);
    }

    private static List<LicenceView.FieldChange> diff(LicenceView before, LicenceInput in) {
        List<LicenceView.FieldChange> out = new ArrayList<>();
        add(out, "licenceNumber", before.licenceNumber(), in.licenceNumber().trim());
        add(out, "licenceType", before.licenceType(), in.licenceType());
        add(out, "issuingAuthority", before.issuingAuthority(), in.issuingAuthority().trim());
        add(out, "issueDate", String.valueOf(before.issueDate()), String.valueOf(in.issueDate()));
        add(out, "expiryDate", String.valueOf(before.expiryDate()), String.valueOf(in.expiryDate()));
        add(out, "remarks", before.remarks() == null ? "" : before.remarks(), in.remarks() == null ? "" : in.remarks().trim());
        return out;
    }

    private static void add(List<LicenceView.FieldChange> out, String field, String from, String to) {
        if (!Objects.equals(from, to)) {
            out.add(new LicenceView.FieldChange(field, from, to));
        }
    }

    private static Map<String, Object> fields(LicenceInput in) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("licenceNumber", in.licenceNumber().trim());
        m.put("licenceType", in.licenceType());
        m.put("issuingAuthority", in.issuingAuthority().trim());
        m.put("issueDate", in.issueDate());
        m.put("expiryDate", in.expiryDate());
        m.put("remarks", in.remarks());
        return m;
    }

    private static MapSqlParameterSource params(LicenceInput in) {
        return new MapSqlParameterSource("no", in.licenceNumber().trim()).addValue("type", in.licenceType())
                .addValue("authority", in.issuingAuthority().trim()).addValue("issued", in.issueDate()).addValue("expires", in.expiryDate())
                .addValue("notes", in.remarks() == null || in.remarks().isBlank() ? null : in.remarks().trim());
    }

    private void checkUnique(String licenceNumber, Long exceptId) {
        Integer taken = jdbc.queryForObject("SELECT count(*) FROM licence.company_licences WHERE lower(licence_no) = lower(:no) "
                + "AND (CAST(:except AS bigint) IS NULL OR id <> CAST(:except AS bigint))",
                new MapSqlParameterSource("no", licenceNumber.trim()).addValue("except", exceptId), Integer.class);
        if (taken != null && taken > 0) {
            throw new ApiException(LicenceErrorCode.DUPLICATE_LICENCE, "Licence number " + licenceNumber.trim() + " is already registered");
        }
    }

    private static void checkDates(LocalDate issue, LocalDate expiry) {
        if (!expiry.isAfter(issue)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The expiry date must be after the issue date");
        }
    }

    private static void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A reason is required to correct a licence");
        }
    }

    private static LicenceRef ref(ResultSet rs) throws SQLException {
        return new LicenceRef(rs.getLong("id"), rs.getString("licence_no"), rs.getString("licence_type"), rs.getString("status"),
                rs.getObject("issued_on", LocalDate.class), rs.getObject("expires_on", LocalDate.class));
    }
}
