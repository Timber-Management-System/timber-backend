package lk.timbertrack.licence.fr05_felling_permit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import lk.timbertrack.admin.fr56_notifications.service.NotificationService;
import lk.timbertrack.admin.fr57_master_data.service.ProtectedAttemptLog;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesService;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesService.SpeciesRef;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr04_company_licence.service.CompanyLicenceService;
import lk.timbertrack.licence.fr04_company_licence.service.CompanyLicenceService.LicenceRef;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.AmendQuotaRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitFormOptions;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitInput;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitSummaryResponse;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-05 felling permits (sequence diagram B "Record felling permit").
 * <ul>
 *   <li>A permit is saved as a DRAFT or sent for approval (PENDING). Sending checks the licence (BR-06: valid today and
 *       through the permit's last day), protected species (BR-02) and the quota split.</li>
 *   <li>Approval is maker-checker (BR-07): the person who recorded the permit cannot approve it.</li>
 *   <li>Quotas are amended, never below what is already felled; every change is kept (BR-09). Nothing is deleted:
 *       a permit is rejected, suspended or expires.</li>
 *   <li>The volume method is copied from master data when the permit is recorded (BR-13).</li>
 * </ul>
 * Other modules read a permit through {@link #ref}, {@link #byNumber} and {@link #requireActiveOn}.
 */
@Service
public class FellingPermitService {

    /** A permit as other modules need it (FR-06 quota, FR-08 transport, FR-15 work orders). */
    public record PermitRef(Long id, String permitNo, Long licenceId, Long siteId, String status, LocalDate validFrom,
            LocalDate validUntil, String quotaType, BigDecimal quotaM3, Integer quotaTrees, String volumeMethod) {
    }

    public static final String TABLE = "licence.felling_permits";
    public static final int EXPIRING_SOON_DAYS = 30;
    /** BR-09: same minimum as the frontend (ADJUSTMENT_REASON_MIN). */
    public static final int REASON_MIN = 10;
    private static final List<String> DEFAULT_AUTHORITIES = List.of("Forest Department", "Divisional Secretariat", "State Timber Corporation");
    private static final Set<String> STATUSES = Set.of("DRAFT", "PENDING", "ACTIVE", "SUSPENDED", "EXPIRED", "REJECTED", "CLOSED");

    private static final String COLUMNS = """
            SELECT p.id, p.permit_no, p.licence_id, l.licence_no, p.issuing_authority, p.valid_from, p.expires_on, p.site_id,
                   COALESCE(s.name, s.site_code) AS site_name, p.quota_type, p.total_quota_m3, p.quota_trees, p.volume_method, p.status,
                   p.notes, p.decision_reason, p.created_by, cu.full_name AS created_by_name, p.approved_by, p.updated_at, p.version,
                   (SELECT COALESCE(sum(e.volume_m3), 0) FROM licence.felling_entries e
                     WHERE e.permit_id = p.id AND e.status = 'APPROVED') AS used_m3
              FROM licence.felling_permits p
              JOIN licence.company_licences l ON l.id = p.licence_id
              LEFT JOIN site.sites s ON s.id = p.site_id
              LEFT JOIN auth.users cu ON cu.id = p.created_by
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final CompanyLicenceService licences;
    private final SpeciesService species;
    private final ProtectedAttemptLog attempts;
    private final VolumeSettingService volumeSettings;
    private final SettingsService settings;
    private final NotificationService notifications;
    private final ObjectMapper objectMapper;

    public FellingPermitService(NamedParameterJdbcTemplate jdbc, AuditService audit, CompanyLicenceService licences, SpeciesService species,
            VolumeSettingService volumeSettings, SettingsService settings, NotificationService notifications, ObjectMapper objectMapper,
            ProtectedAttemptLog attempts) {
        this.attempts = attempts;
        this.jdbc = jdbc;
        this.audit = audit;
        this.licences = licences;
        this.species = species;
        this.volumeSettings = volumeSettings;
        this.settings = settings;
        this.notifications = notifications;
        this.objectMapper = objectMapper;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** S-02.1 register. Filters: q (permit, licence or site), status (a stored status, or "expiring" = active and ending within 30 days). */
    @Transactional(readOnly = true)
    public PageResponse<PermitView> list(PageQuery page, String status) {
        MapSqlParameterSource p = new MapSqlParameterSource("today", CompanyClock.today()).addValue("soon", EXPIRING_SOON_DAYS);
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(p.permit_no ILIKE :q OR l.licence_no ILIKE :q OR s.name ILIKE :q OR s.site_code ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if ("expiring".equalsIgnoreCase(status)) {
            where.add("p.status = 'ACTIVE' AND p.expires_on >= :today AND p.expires_on <= CAST(:today AS date) + :soon");
        } else if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            if (!STATUSES.contains(s)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown status " + status);
            }
            where.add("p.status = :status");
            p.addValue("status", s);
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("""
                SELECT count(*) FROM licence.felling_permits p
                  JOIN licence.company_licences l ON l.id = p.licence_id
                  LEFT JOIN site.sites s ON s.id = p.site_id""" + filter, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(COLUMNS + filter + " ORDER BY p.created_at DESC, p.id DESC LIMIT :limit OFFSET :offset", p,
                (rs, i) -> row(rs));
        return new PageResponse<>(rows.stream().map(this::view).toList(), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public PermitSummaryResponse summary() {
        return jdbc.queryForObject("""
                SELECT count(*) AS total,
                       count(*) FILTER (WHERE status = 'ACTIVE') AS active,
                       count(*) FILTER (WHERE status = 'PENDING') AS pending,
                       count(*) FILTER (WHERE status = 'ACTIVE' AND expires_on >= :today AND expires_on <= CAST(:today AS date) + :soon) AS soon,
                       count(*) FILTER (WHERE status = 'SUSPENDED') AS suspended,
                       count(*) FILTER (WHERE status = 'EXPIRED') AS expired
                  FROM licence.felling_permits
                """, new MapSqlParameterSource("today", CompanyClock.today()).addValue("soon", EXPIRING_SOON_DAYS),
                (rs, i) -> new PermitSummaryResponse(rs.getLong("total"), rs.getLong("active"), rs.getLong("pending"), rs.getLong("soon"),
                        rs.getLong("suspended"), rs.getLong("expired")));
    }

    @Transactional(readOnly = true)
    public PermitView get(Long id) {
        return view(load(id));
    }

    /** S-02.3 drop-downs: licences valid today (FR-04), authorities, sites with their lots (FR-10), species (FR-57). */
    @Transactional(readOnly = true)
    public PermitFormOptions formOptions() {
        String holder = settings.companyName();
        List<PermitFormOptions.LicenceOption> licenceOptions = licences.validToday().stream()
                .map(l -> new PermitFormOptions.LicenceOption(l.licenceNumber(), holder, l.expiryDate())).toList();
        Set<String> authorities = new LinkedHashSet<>(DEFAULT_AUTHORITIES);
        authorities.addAll(new TreeSet<>(jdbc.getJdbcTemplate().queryForList(
                "SELECT DISTINCT issuing_authority FROM licence.felling_permits WHERE issuing_authority IS NOT NULL", String.class)));
        Map<Long, String> siteNames = new LinkedHashMap<>();
        Map<Long, List<String>> lots = new LinkedHashMap<>();
        jdbc.getJdbcTemplate().query("SELECT id, COALESCE(name, site_code) AS name FROM site.sites ORDER BY 2, id", rs -> {
            siteNames.put(rs.getLong("id"), rs.getString("name"));
            lots.put(rs.getLong("id"), new ArrayList<>());
        });
        jdbc.getJdbcTemplate().query("SELECT site_id, lot_no FROM site.lots ORDER BY site_id, lot_no", rs -> {
            List<String> list = lots.get(rs.getLong("site_id"));
            if (list != null) {
                list.add(rs.getString("lot_no"));
            }
        });
        List<PermitFormOptions.SiteOption> sites = siteNames.entrySet().stream()
                .map(e -> new PermitFormOptions.SiteOption(e.getValue(), lots.get(e.getKey()))).toList();
        List<SpeciesRef> active = species.activeRefs();
        return new PermitFormOptions(licenceOptions, List.copyOf(authorities), sites,
                active.stream().filter(s -> !s.protectedSpecies()).map(SpeciesRef::name).toList(),
                active.stream().filter(SpeciesRef::protectedSpecies).map(SpeciesRef::name).toList(),
                volumeSettings.current().method().name());
    }

    // ---- recording ----------------------------------------------------------------------------------------------

    @Transactional
    public PermitView create(PermitInput in) {
        Resolved r = resolve(in, null);
        Long me = CurrentUser.idOrNull();
        String status = in.draft() ? "DRAFT" : "PENDING";
        Long id = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3, quota_trees, volume_method, notes, created_by, updated_by)
                VALUES (:no, :licence, :site, :authority, :from, :from, :until, :status, :quotaType, :quotaM3, :quotaTrees, :method, :notes, :me, :me)
                RETURNING id
                """, params(in, r).addValue("status", status).addValue("me", me), Long.class);
        writeChildren(id, r);
        audit.record("CREATE", TABLE, id, null, snapshot(in, r, status));
        if (!in.draft()) {
            askForApproval(id, r.permitNo());
        }
        return get(id);
    }

    /** Only a DRAFT or PENDING permit can be edited; a PENDING one cannot go back to DRAFT. */
    @Transactional
    public PermitView update(Long id, PermitInput in) {
        Row before = load(id);
        if (!"DRAFT".equals(before.status()) && !"PENDING".equals(before.status())) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "A " + before.status() + " permit can't be edited. Amend its quota instead.");
        }
        if (in.draft() && !"DRAFT".equals(before.status())) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "A permit waiting for approval can't go back to draft");
        }
        if (in.version() != null && in.version() != before.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This permit was changed by someone else. Reload it and try again.");
        }
        Resolved r = resolve(in, id);
        String status = in.draft() ? "DRAFT" : "PENDING";
        jdbc.update("""
                UPDATE licence.felling_permits
                   SET permit_no = :no, licence_id = :licence, site_id = :site, issuing_authority = :authority, issued_on = :from,
                       valid_from = :from, expires_on = :until, status = :status, quota_type = :quotaType, total_quota_m3 = :quotaM3,
                       quota_trees = :quotaTrees, volume_method = :method, notes = :notes, updated_at = now(), updated_by = :me,
                       version = version + 1
                 WHERE id = :id
                """, params(in, r).addValue("status", status).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        // Lots and species of a permit that is not approved yet have nothing recorded against them.
        MapSqlParameterSource byPermit = new MapSqlParameterSource("id", id);
        jdbc.update("DELETE FROM licence.permit_lots WHERE permit_id = :id", byPermit);
        jdbc.update("DELETE FROM licence.permit_species_quotas WHERE permit_id = :id", byPermit);
        writeChildren(id, r);
        audit.record("UPDATE", TABLE, id, snapshot(view(before)), snapshot(in, r, status));
        if ("DRAFT".equals(before.status()) && !in.draft()) {
            askForApproval(id, r.permitNo());
        }
        return get(id);
    }

    // ---- decisions ----------------------------------------------------------------------------------------------

    /** BR-07: someone other than the recorder approves. The licence is checked again (BR-06). */
    @Transactional
    public PermitView approve(Long id, String reason) {
        Row p = load(id);
        if (!"PENDING".equals(p.status())) {
            throw new ApiException(PermitErrorCode.ALREADY_DECIDED, "Permit " + p.permitNo() + " is " + p.status() + ", not waiting for approval");
        }
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(p.createdById(), me);
        if (p.validUntil().isBefore(CompanyClock.today())) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "Permit " + p.permitNo() + " ended on " + p.validUntil());
        }
        checkLicence(licences.ref(p.licenceId()).orElse(null), p.validUntil());
        jdbc.update("""
                UPDATE licence.felling_permits
                   SET status = 'ACTIVE', approved_by = :me, approved_at = now(), decision_reason = :reason, updated_at = now(),
                       updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("me", me).addValue("reason", blankToNull(reason)).addValue("id", id));
        audit.record("APPROVE", TABLE, id, Map.of("status", "PENDING"), decision("ACTIVE", reason));
        return get(id);
    }

    @Transactional
    public PermitView reject(Long id, String reason) {
        Row p = load(id);
        if (!"PENDING".equals(p.status())) {
            throw new ApiException(PermitErrorCode.ALREADY_DECIDED, "Permit " + p.permitNo() + " is " + p.status() + ", not waiting for approval");
        }
        requireReason(reason);
        setStatus(id, "REJECTED", reason, false);
        audit.record("REJECT", TABLE, id, Map.of("status", "PENDING"), decision("REJECTED", reason));
        return get(id);
    }

    /** Stops felling under the permit (FR-06 blocks entries on a permit that is not ACTIVE). */
    @Transactional
    public PermitView suspend(Long id, String reason) {
        Row p = load(id);
        if (!"ACTIVE".equals(p.status())) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "Only an active permit can be suspended");
        }
        requireReason(reason);
        setStatus(id, "SUSPENDED", reason, true);
        audit.record("SUSPEND", TABLE, id, Map.of("status", "ACTIVE"), decision("SUSPENDED", reason));
        notifications.notifyRoles("felling-blocked", "Felling permit " + p.permitNo() + " suspended",
                "No felling can be recorded under " + p.permitNo() + ": " + reason.trim(), "/licence-permit/felling-permit", TABLE, id);
        return get(id);
    }

    @Transactional
    public PermitView reinstate(Long id, String reason) {
        Row p = load(id);
        if (!"SUSPENDED".equals(p.status())) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "Only a suspended permit can be reinstated");
        }
        requireReason(reason);
        if (p.validUntil().isBefore(CompanyClock.today())) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "Permit " + p.permitNo() + " ended on " + p.validUntil());
        }
        checkLicence(licences.ref(p.licenceId()).orElse(null), null);
        setStatus(id, "ACTIVE", reason, false);
        audit.record("REINSTATE", TABLE, id, Map.of("status", "SUSPENDED"), decision("ACTIVE", reason));
        return get(id);
    }

    /** S-18.3: a new total quota from the authority. Never below what is already felled (BR-01); kept as an amendment (BR-09). */
    @Transactional
    public PermitView amend(Long id, AmendQuotaRequest in) {
        Row p = load(id);
        if (!"ACTIVE".equals(p.status()) && !"SUSPENDED".equals(p.status())) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "Only an active or suspended permit's quota can be amended");
        }
        requireReason(in.reason());
        BigDecimal newQuota = m3(in.newQuotaM3());
        if (newQuota.compareTo(p.usedM3()) < 0) {
            throw new ApiException(PermitErrorCode.QUOTA_BELOW_USED,
                    "The new quota can't be lower than the " + p.usedM3().toPlainString() + " m³ already felled");
        }
        BigDecimal oldQuota = p.quotaM3() == null ? BigDecimal.ZERO : p.quotaM3();
        List<PermitView.SpeciesQuota> split = speciesQuotas(id);
        if (split.size() == 1) {
            if (newQuota.compareTo(split.get(0).usedM3()) < 0) {
                throw new ApiException(PermitErrorCode.QUOTA_BELOW_USED,
                        "The new quota can't be lower than the " + split.get(0).usedM3().toPlainString() + " m³ already felled");
            }
            jdbc.update("UPDATE licence.permit_species_quotas SET quota_m3 = :q, updated_at = now(), version = version + 1 WHERE permit_id = :id",
                    new MapSqlParameterSource("q", newQuota).addValue("id", id));
        }
        Long me = CurrentUser.idOrNull();
        Integer count = jdbc.queryForObject("SELECT count(*) FROM licence.permit_amendments WHERE permit_id = :id",
                new MapSqlParameterSource("id", id), Integer.class);
        Map<String, Object> oldValues = Map.of("quotaM3", oldQuota);
        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("quotaM3", newQuota);
        newValues.put("effectiveFrom", in.effectiveFrom().toString());
        newValues.put("authorityRef", in.authorityRef().trim());
        newValues.put("documentName", blankToNull(in.documentName()));
        Long amendmentId = jdbc.queryForObject("""
                INSERT INTO licence.permit_amendments (permit_id, amendment_no, reason, old_values, new_values, status, created_by, updated_by)
                VALUES (:id, :no, :reason, CAST(:old AS jsonb), CAST(:new AS jsonb), 'APPLIED', :me, :me) RETURNING id
                """, new MapSqlParameterSource("id", id).addValue("no", p.permitNo() + "-A" + ((count == null ? 0 : count) + 1))
                .addValue("reason", in.reason().trim()).addValue("old", json(oldValues)).addValue("new", json(newValues)).addValue("me", me),
                Long.class);
        jdbc.update("""
                UPDATE licence.felling_permits SET total_quota_m3 = :q, updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :id
                """, new MapSqlParameterSource("q", newQuota).addValue("me", me).addValue("id", id));
        Map<String, Object> audited = new LinkedHashMap<>(newValues);
        audited.put("amendmentId", amendmentId);
        audited.put("reason", in.reason().trim());
        audit.record("AMEND", TABLE, id, oldValues, audited);
        return get(id);
    }

    /** Nightly: an ACTIVE, SUSPENDED or PENDING permit whose last day has passed becomes EXPIRED. */
    @Transactional
    public int expireLapsed() {
        List<Long> ids = jdbc.queryForList("""
                UPDATE licence.felling_permits SET status = 'EXPIRED', updated_at = now(), version = version + 1
                 WHERE status IN ('ACTIVE', 'SUSPENDED', 'PENDING') AND expires_on < :today
                RETURNING id
                """, new MapSqlParameterSource("today", CompanyClock.today()), Long.class);
        for (Long id : ids) {
            audit.record("EXPIRE", TABLE, id, null, Map.of("status", "EXPIRED"));
        }
        return ids.size();
    }

    // ---- for other modules --------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<PermitRef> ref(Long id) {
        return jdbc.query(COLUMNS + " WHERE p.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> refOf(row(rs))).stream().findFirst();
    }

    @Transactional(readOnly = true)
    public Optional<PermitRef> byNumber(String permitNo) {
        return jdbc.query(COLUMNS + " WHERE upper(p.permit_no) = upper(:no)",
                new MapSqlParameterSource("no", permitNo == null ? "" : permitNo.trim()), (rs, i) -> refOf(row(rs))).stream().findFirst();
    }

    /** FR-10: a permit a lot can still be added to (DRAFT, PENDING or ACTIVE). {@code siteId} is null when the permit has no site yet. */
    public record LinkablePermit(Long id, String permitNo, Long siteId, String site, String status, LocalDate validUntil) {
    }

    public static final Set<String> LINKABLE_STATUSES = Set.of("DRAFT", "PENDING", "ACTIVE");

    /** FR-10 register form: permits that lots can be linked to, newest first. */
    @Transactional(readOnly = true)
    public List<LinkablePermit> linkablePermits() {
        return jdbc.query("""
                SELECT p.id, p.permit_no, p.site_id, COALESCE(s.name, s.site_code) AS site_name, p.status, p.expires_on
                  FROM licence.felling_permits p LEFT JOIN site.sites s ON s.id = p.site_id
                 WHERE p.status IN (:statuses) ORDER BY p.valid_from DESC NULLS LAST, p.id DESC""",
                new MapSqlParameterSource("statuses", LINKABLE_STATUSES),
                (rs, i) -> new LinkablePermit(rs.getLong("id"), rs.getString("permit_no"), rs.getObject("site_id", Long.class),
                        rs.getString("site_name"), rs.getString("status"), rs.getObject("expires_on", LocalDate.class)));
    }

    /**
     * FR-10: adds one lot to a permit's lot list. The caller has checked that the permit is linkable and that the lot
     * belongs to the permit's site; a permit without a site takes the lot's site. Adding a lot twice changes nothing.
     */
    @Transactional
    public void addLot(Long permitId, Long siteId, Long lotId) {
        MapSqlParameterSource p = new MapSqlParameterSource("id", permitId).addValue("site", siteId).addValue("lot", lotId)
                .addValue("me", CurrentUser.idOrNull()).addValue("statuses", LINKABLE_STATUSES);
        int changed = jdbc.update("""
                UPDATE licence.felling_permits SET site_id = COALESCE(site_id, :site), updated_at = now(), updated_by = :me
                 WHERE id = :id AND status IN (:statuses) AND (site_id IS NULL OR site_id = :site)""", p);
        if (changed == 0) {
            throw new ApiException(PermitErrorCode.NOT_EDITABLE, "Felling permit " + permitId + " can't take lots from this site");
        }
        int added = jdbc.update("""
                INSERT INTO licence.permit_lots (permit_id, lot_id, created_by, updated_by)
                SELECT :id, :lot, :me, :me WHERE NOT EXISTS (SELECT 1 FROM licence.permit_lots WHERE permit_id = :id AND lot_id = :lot)""", p);
        if (added > 0) {
            audit.record("LINK_LOT", TABLE, permitId, null, Map.of("lotId", lotId, "siteId", siteId));
        }
    }

    /** BR-06: felling, transport or a work order needs an ACTIVE permit whose period covers {@code onDate}. */
    @Transactional(readOnly = true)
    public PermitRef requireActiveOn(Long permitId, LocalDate onDate) {
        PermitRef permit = ref(permitId).orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Felling permit " + permitId + " was not found"));
        LocalDate day = onDate == null ? CompanyClock.today() : onDate;
        if (!"ACTIVE".equals(permit.status())) {
            throw new BusinessRuleViolation(BusinessRuleCode.PERMIT_NOT_VALID, "felling permit " + permit.permitNo() + " is " + permit.status());
        }
        if ((permit.validFrom() != null && day.isBefore(permit.validFrom())) || day.isAfter(permit.validUntil())) {
            throw new BusinessRuleViolation(BusinessRuleCode.PERMIT_NOT_VALID,
                    "felling permit " + permit.permitNo() + " is valid " + permit.validFrom() + " to " + permit.validUntil());
        }
        return permit;
    }

    // ---- checks -------------------------------------------------------------------------------------------------

    private record Resolved(String permitNo, Long licenceId, Long siteId, List<Long> lotIds, List<SpeciesRef> species,
            Map<Long, BigDecimal> speciesQuotas, String quotaType, BigDecimal quotaM3, Integer quotaTrees, String volumeMethod) {
    }

    private Resolved resolve(PermitInput in, Long selfId) {
        String permitNo = in.permitNo().trim().toUpperCase(Locale.ROOT);
        Integer taken = jdbc.queryForObject("SELECT count(*) FROM licence.felling_permits WHERE upper(permit_no) = :no "
                + "AND (CAST(:self AS bigint) IS NULL OR id <> CAST(:self AS bigint))",
                new MapSqlParameterSource("no", permitNo).addValue("self", selfId), Integer.class);
        if (taken != null && taken > 0) {
            throw new ApiException(PermitErrorCode.DUPLICATE_PERMIT_NO, "Permit " + permitNo + " is already recorded");
        }
        LicenceRef licence = licences.byNumber(in.licenceNo())
                .orElseThrow(() -> new ApiException(PermitErrorCode.LICENCE_EXPIRED, "Licence " + in.licenceNo().trim() + " is not registered"));
        if (in.validUntil().isBefore(in.validFrom())) {
            throw invalid("validUntil", "The permit must end on or after its first day");
        }

        Long siteId = null;
        List<Long> lotIds = new ArrayList<>();
        if (in.site() != null && !in.site().isBlank()) {
            siteId = jdbc.query("SELECT id FROM site.sites WHERE lower(COALESCE(name, site_code)) = lower(:s) OR lower(site_code) = lower(:s) "
                    + "ORDER BY id LIMIT 1", new MapSqlParameterSource("s", in.site().trim()), (rs, i) -> rs.getLong("id"))
                    .stream().findFirst().orElseThrow(() -> invalid("site", "Site " + in.site().trim() + " is not registered"));
            for (String lot : new LinkedHashSet<>(in.lotsOrEmpty())) {
                Long siteRef = siteId;
                lotIds.add(jdbc.query("SELECT id FROM site.lots WHERE site_id = :site AND lower(lot_no) = lower(:lot)",
                        new MapSqlParameterSource("site", siteRef).addValue("lot", lot.trim()), (rs, i) -> rs.getLong("id"))
                        .stream().findFirst().orElseThrow(() -> invalid("lots", "Lot " + lot.trim() + " is not part of " + in.site().trim())));
            }
        } else if (!in.lotsOrEmpty().isEmpty()) {
            throw invalid("site", "Pick the site of the lots");
        }

        List<SpeciesRef> picked = new ArrayList<>();
        for (String name : new LinkedHashSet<>(in.speciesOrEmpty())) {
            SpeciesRef ref = species.find(name.trim()).filter(SpeciesRef::active)
                    .orElseThrow(() -> invalid("species", "Species " + name.trim() + " is not an active species"));
            if (ref.protectedSpecies()) {
                attempts.record(ref.id(), ProtectedAttemptLog.Source.FELLING_PERMIT, in.site());
                throw new ApiException(PermitErrorCode.SPECIES_PROTECTED, ref.name() + " is a protected species and can't be on a felling permit");
            }
            if (picked.stream().noneMatch(s -> s.id().equals(ref.id()))) {
                picked.add(ref);
            }
        }

        String quotaType = in.quotaType() == null ? "VOLUME" : in.quotaType();
        BigDecimal quotaM3 = in.quotaM3() == null ? null : m3(in.quotaM3());
        Map<Long, BigDecimal> split = new LinkedHashMap<>();
        if (picked.size() == 1 && quotaM3 != null) {
            split.put(picked.get(0).id(), quotaM3);
        } else {
            for (PermitInput.SpeciesQuotaInput q : in.speciesQuotasOrEmpty()) {
                SpeciesRef ref = picked.stream().filter(s -> s.name().equalsIgnoreCase(q.species().trim()) || s.code().equalsIgnoreCase(q.species().trim()))
                        .findFirst().orElseThrow(() -> invalid("speciesQuotas", q.species().trim() + " is not one of the permit's species"));
                split.put(ref.id(), m3(q.quotaM3()));
            }
        }

        if (!in.draft()) {
            LocalDate today = CompanyClock.today();
            if (in.validUntil().isBefore(today)) {
                throw invalid("validUntil", "The permit period has already ended");
            }
            if (siteId == null) {
                throw invalid("site", "Pick the site");
            }
            if (lotIds.isEmpty()) {
                throw invalid("lots", "Pick at least one lot");
            }
            if (picked.isEmpty()) {
                throw invalid("species", "Pick at least one species");
            }
            if (quotaM3 == null || quotaM3.signum() <= 0) {
                throw invalid("quotaM3", "Enter the quota in m³");
            }
            if ("TREES".equals(quotaType) && (in.quotaTrees() == null || in.quotaTrees() <= 0)) {
                throw invalid("quotaTrees", "Enter the number of trees");
            }
            if (picked.size() > 1) {
                if (split.size() != picked.size()) {
                    throw invalid("speciesQuotas", "Give a quota for every species");
                }
                BigDecimal sum = split.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                if (sum.compareTo(quotaM3) != 0) {
                    throw invalid("speciesQuotas", "The species quotas add up to " + sum.toPlainString() + " m³, not " + quotaM3.toPlainString());
                }
            }
            checkLicence(licence, in.validUntil());
        }
        return new Resolved(permitNo, licence.id(), siteId, lotIds, picked, split, quotaType, quotaM3,
                "TREES".equals(quotaType) ? in.quotaTrees() : null, volumeSettings.current().method().name());
    }

    /** BR-06 with the frontend's codes: valid today, and (when {@code until} is given) through the permit's last day. */
    private static void checkLicence(LicenceRef licence, LocalDate until) {
        LocalDate today = CompanyClock.today();
        if (licence == null || !"ACTIVE".equals(licence.status()) || licence.expiryDate() == null || licence.expiryDate().isBefore(today)) {
            throw new ApiException(PermitErrorCode.LICENCE_EXPIRED,
                    "Licence " + (licence == null ? "" : licence.licenceNumber()) + " is not valid. Renew it before adding permits under it.");
        }
        if (until != null && licence.expiryDate().isBefore(until)) {
            throw new ApiException(PermitErrorCode.LICENCE_ENDS_BEFORE_PERMIT,
                    "Licence " + licence.licenceNumber() + " ends on " + licence.expiryDate() + ", before the permit does");
        }
    }

    private static void requireReason(String reason) {
        if (reason == null || reason.trim().length() < REASON_MIN) {
            throw new ApiException(PermitErrorCode.REASON_REQUIRED, "Give a reason of at least " + REASON_MIN + " characters");
        }
    }

    private static ApiException invalid(String field, String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, field + ": " + message);
    }

    // ---- writing ------------------------------------------------------------------------------------------------

    private void writeChildren(Long id, Resolved r) {
        Long me = CurrentUser.idOrNull();
        for (Long lot : r.lotIds()) {
            jdbc.update("INSERT INTO licence.permit_lots (permit_id, lot_id, created_by, updated_by) VALUES (:id, :lot, :me, :me)",
                    new MapSqlParameterSource("id", id).addValue("lot", lot).addValue("me", me));
        }
        for (SpeciesRef s : r.species()) {
            jdbc.update("""
                    INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3, created_by, updated_by)
                    VALUES (:id, :species, :quota, :me, :me)
                    """, new MapSqlParameterSource("id", id).addValue("species", s.id()).addValue("quota", r.speciesQuotas().get(s.id()))
                    .addValue("me", me));
        }
    }

    private void setStatus(Long id, String status, String reason, boolean suspended) {
        jdbc.update("""
                UPDATE licence.felling_permits
                   SET status = :status, decision_reason = CAST(:reason AS text),
                       suspend_reason = CASE WHEN CAST(:suspended AS boolean) THEN CAST(:reason AS text) END,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("status", status).addValue("reason", blankToNull(reason)).addValue("suspended", suspended)
                .addValue("me", CurrentUser.idOrNull()).addValue("id", id));
    }

    private void askForApproval(Long id, String permitNo) {
        notifications.notifyRoles("approval-waiting", "Felling permit " + permitNo + " needs approval",
                "Permit " + permitNo + " was sent for approval.", "/licence-permit/felling-permit", TABLE, id);
    }

    private static MapSqlParameterSource params(PermitInput in, Resolved r) {
        return new MapSqlParameterSource("no", r.permitNo()).addValue("licence", r.licenceId()).addValue("site", r.siteId())
                .addValue("authority", in.issuedBy().trim()).addValue("from", in.validFrom()).addValue("until", in.validUntil())
                .addValue("quotaType", r.quotaType()).addValue("quotaM3", r.quotaM3()).addValue("quotaTrees", r.quotaTrees())
                .addValue("method", r.volumeMethod()).addValue("notes", blankToNull(in.notes()));
    }

    // ---- views --------------------------------------------------------------------------------------------------

    private record Row(Long id, String permitNo, Long licenceId, String licenceNo, String issuedBy, LocalDate validFrom, LocalDate validUntil,
            Long siteId, String site, String quotaType, BigDecimal quotaM3, Integer quotaTrees, String volumeMethod, String status, String notes,
            String decisionReason, Long createdById, String createdBy, Long approvedBy, java.time.Instant updatedAt, long version, BigDecimal usedM3) {
    }

    private Row load(Long id) {
        return jdbc.query(COLUMNS + " WHERE p.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> row(rs)).stream().findFirst()
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Felling permit " + id + " was not found"));
    }

    private static Row row(ResultSet rs) throws SQLException {
        return new Row(rs.getLong("id"), rs.getString("permit_no"), rs.getLong("licence_id"), rs.getString("licence_no"),
                rs.getString("issuing_authority"), rs.getObject("valid_from", LocalDate.class), rs.getObject("expires_on", LocalDate.class),
                rs.getObject("site_id", Long.class), rs.getString("site_name"), rs.getString("quota_type"), rs.getBigDecimal("total_quota_m3"),
                rs.getObject("quota_trees", Integer.class), rs.getString("volume_method"), rs.getString("status"), rs.getString("notes"),
                rs.getString("decision_reason"), rs.getObject("created_by", Long.class), rs.getString("created_by_name"),
                rs.getObject("approved_by", Long.class), rs.getTimestamp("updated_at").toInstant(), rs.getLong("version"),
                m3(rs.getBigDecimal("used_m3")));
    }

    private PermitView view(Row r) {
        List<PermitView.SpeciesQuota> quotas = speciesQuotas(r.id());
        List<String> lots = jdbc.queryForList("""
                SELECT lo.lot_no FROM licence.permit_lots pl JOIN site.lots lo ON lo.id = pl.lot_id WHERE pl.permit_id = :id ORDER BY lo.lot_no
                """, new MapSqlParameterSource("id", r.id()), String.class);
        return new PermitView(String.valueOf(r.id()), r.permitNo(), r.licenceNo(), r.issuedBy(), r.validFrom(), r.validUntil(), r.site(), lots,
                quotas.stream().map(PermitView.SpeciesQuota::species).toList(), r.quotaType(), r.quotaM3() == null ? BigDecimal.ZERO : r.quotaM3(),
                r.quotaTrees(), quotas.stream().filter(q -> q.quotaM3() != null).toList(), r.usedM3(),
                r.volumeMethod() == null ? volumeSettings.current().method().name() : r.volumeMethod(), r.status(), r.notes(), r.decisionReason(),
                amendments(r.id()), r.createdBy() == null ? "System" : r.createdBy(), r.createdById(), r.approvedBy(), r.updatedAt(), r.version());
    }

    private List<PermitView.SpeciesQuota> speciesQuotas(Long permitId) {
        return jdbc.query("""
                SELECT sp.common_name AS name, q.quota_m3, q.used_m3 FROM licence.permit_species_quotas q JOIN admin.species sp ON sp.id = q.species_id
                 WHERE q.permit_id = :id ORDER BY q.id
                """, new MapSqlParameterSource("id", permitId), (rs, i) -> new PermitView.SpeciesQuota(rs.getString("name"),
                rs.getBigDecimal("quota_m3") == null ? null : m3(rs.getBigDecimal("quota_m3")), m3(rs.getBigDecimal("used_m3"))));
    }

    /** Newest first, like the frontend's list. */
    private List<PermitView.Amendment> amendments(Long permitId) {
        return jdbc.query("""
                SELECT a.id, a.reason, a.old_values::text AS ov, a.new_values::text AS nv, a.created_at, u.full_name
                  FROM licence.permit_amendments a LEFT JOIN auth.users u ON u.id = a.created_by
                 WHERE a.permit_id = :id ORDER BY a.created_at DESC, a.id DESC
                """, new MapSqlParameterSource("id", permitId), (rs, i) -> {
            JsonNode ov = tree(rs.getString("ov"));
            JsonNode nv = tree(rs.getString("nv"));
            return new PermitView.Amendment(String.valueOf(rs.getLong("id")), ov.path("quotaM3").decimalValue(), nv.path("quotaM3").decimalValue(),
                    nv.hasNonNull("effectiveFrom") ? LocalDate.parse(nv.get("effectiveFrom").asText()) : null, nv.path("authorityRef").asText(null),
                    rs.getString("reason"), nv.path("documentName").asText(null),
                    rs.getString("full_name") == null ? "System" : rs.getString("full_name"), rs.getTimestamp("created_at").toInstant());
        });
    }

    private static PermitRef refOf(Row r) {
        return new PermitRef(r.id(), r.permitNo(), r.licenceId(), r.siteId(), r.status(), r.validFrom(), r.validUntil(), r.quotaType(),
                r.quotaM3(), r.quotaTrees(), r.volumeMethod());
    }

    private static Map<String, Object> snapshot(PermitInput in, Resolved r, String status) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("permitNo", r.permitNo());
        m.put("licenceNo", in.licenceNo().trim());
        m.put("issuedBy", in.issuedBy().trim());
        m.put("validFrom", in.validFrom().toString());
        m.put("validUntil", in.validUntil().toString());
        m.put("site", blankToNull(in.site()));
        m.put("lots", in.lotsOrEmpty());
        m.put("species", r.species().stream().map(SpeciesRef::name).toList());
        m.put("quotaType", r.quotaType());
        m.put("quotaM3", r.quotaM3());
        m.put("quotaTrees", r.quotaTrees());
        m.put("status", status);
        return m;
    }

    private static Map<String, Object> snapshot(PermitView v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("permitNo", v.permitNo());
        m.put("licenceNo", v.licenceNo());
        m.put("issuedBy", v.issuedBy());
        m.put("validFrom", String.valueOf(v.validFrom()));
        m.put("validUntil", String.valueOf(v.validUntil()));
        m.put("site", v.site());
        m.put("lots", v.lots());
        m.put("species", v.species());
        m.put("quotaType", v.quotaType());
        m.put("quotaM3", v.quotaM3());
        m.put("quotaTrees", v.quotaTrees());
        m.put("status", v.status());
        return m;
    }

    private static Map<String, Object> decision(String status, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", status);
        m.put("reason", blankToNull(reason));
        return m;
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

    private static BigDecimal m3(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(3) : value.setScale(3, RoundingMode.HALF_UP);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
