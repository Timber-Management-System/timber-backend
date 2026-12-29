package lk.timbertrack.licence.fr06_quota_tracking.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.service.NotificationService;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br01_permit_quota.PermitQuotaRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr04_company_licence.service.CompanyLicenceService;
import lk.timbertrack.licence.fr04_company_licence.service.CompanyLicenceService.LicenceRef;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryInput;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryView;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaPermitView;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.RecordFellingResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * FR-06 quota tracking (frontend docs/api/fr-06-fr-07-proposed-contract.md, reference implementation quota-server.ts).
 * Recording felling happens in one transaction with the permit row locked, so two officers can never both spend the
 * last of a quota: check the permit (ACTIVE, date inside its period, licence valid: BR-06), check the version the user
 * saw, check the quota (BR-01), insert the entry, add to the species' used quota and bump the permit's version.
 * An attempt over the quota is refused and kept as a BLOCKED entry (in its own transaction, so it survives the refusal).
 * Entries are never edited or deleted (BR-09); corrections are quota amendments (FR-05).
 */
@Service
public class QuotaService {

    public static final String TABLE = "licence.felling_entries";
    /** quota-used notification when approved felling first reaches this share of the quota. */
    public static final BigDecimal WARN_SHARE = new BigDecimal("0.80");
    private static final List<String> SHOWN_STATUSES = List.of("ACTIVE", "SUSPENDED", "EXPIRED");

    private static final String PERMIT_COLUMNS = """
            SELECT p.id, p.permit_no, p.licence_id, COALESCE(s.name, s.site_code) AS site_name, p.total_quota_m3, p.status,
                   p.valid_from, p.expires_on, p.version,
                   (SELECT COALESCE(sum(e.volume_m3), 0) FROM licence.felling_entries e
                     WHERE e.permit_id = p.id AND e.status = 'APPROVED') AS used_m3
              FROM licence.felling_permits p
              LEFT JOIN site.sites s ON s.id = p.site_id
            """;

    private static final String ENTRY_COLUMNS = """
            SELECT e.id, e.reference, e.permit_id, p.permit_no, e.felled_on, COALESCE(s.name, s.site_code) AS site_name,
                   sp.common_name AS species, e.log_count, e.volume_m3, e.remaining_after_m3, e.status, e.block_reason, e.block_code,
                   u.full_name, e.recorded_at
              FROM licence.felling_entries e
              JOIN licence.felling_permits p ON p.id = e.permit_id
              LEFT JOIN site.sites s ON s.id = p.site_id
              LEFT JOIN admin.species sp ON sp.id = e.species_id
              LEFT JOIN auth.users u ON u.id = e.recorded_by
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final CompanyLicenceService licences;
    private final NotificationService notifications;
    private final TransactionTemplate separateTransaction;

    public QuotaService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, CompanyLicenceService licences,
            NotificationService notifications, PlatformTransactionManager transactions) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.licences = licences;
        this.notifications = notifications;
        this.separateTransaction = new TransactionTemplate(transactions);
        this.separateTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Approved permits (ACTIVE, SUSPENDED, EXPIRED) with their quota. Filters: q (permit or site), status. */
    @Transactional(readOnly = true)
    public PageResponse<QuotaPermitView> permits(PageQuery page, String status) {
        MapSqlParameterSource p = new MapSqlParameterSource("statuses", SHOWN_STATUSES);
        List<String> where = new ArrayList<>(List.of("p.status IN (:statuses)"));
        if (status != null && !status.isBlank()) {
            where.add("p.status = :status");
            p.addValue("status", status.trim().toUpperCase(Locale.ROOT));
        }
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(p.permit_no ILIKE :q OR s.name ILIKE :q OR s.site_code ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        String filter = " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM licence.felling_permits p LEFT JOIN site.sites s ON s.id = p.site_id" + filter,
                p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<QuotaPermitView> rows = jdbc.query(PERMIT_COLUMNS + filter
                + " ORDER BY CASE p.status WHEN 'ACTIVE' THEN 0 WHEN 'SUSPENDED' THEN 1 ELSE 2 END, p.expires_on, p.id LIMIT :limit OFFSET :offset",
                p, (rs, i) -> permit(rs));
        return new PageResponse<>(rows.stream().map(this::withSpecies).toList(), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public QuotaPermitView permit(Long permitId) {
        return withSpecies(loadPermit(permitId, false));
    }

    /** FR-06.2: a permit's entries, APPROVED and BLOCKED, newest first. */
    @Transactional(readOnly = true)
    public PageResponse<FellingEntryView> entries(Long permitId, PageQuery page) {
        loadPermit(permitId, false);
        return entryPage(page, "e.permit_id = :permit", new MapSqlParameterSource("permit", permitId));
    }

    /** All entries, filtered by status (APPROVED or BLOCKED) and permit. FR-06.4 blocked attempts: status=BLOCKED. */
    @Transactional(readOnly = true)
    public PageResponse<FellingEntryView> allEntries(PageQuery page, String status, Long permitId) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>(List.of("TRUE"));
        if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            if (!s.equals("APPROVED") && !s.equals("BLOCKED")) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "status is APPROVED or BLOCKED");
            }
            where.add("e.status = :status");
            p.addValue("status", s);
        }
        if (permitId != null) {
            where.add("e.permit_id = :permit");
            p.addValue("permit", permitId);
        }
        return entryPage(page, String.join(" AND ", where), p);
    }

    // ---- recording ----------------------------------------------------------------------------------------------

    /** POST /licence-permit/quota/felling-entries. The Idempotency-Key header makes a double submit save once. */
    @Transactional
    public RecordFellingResponse record(FellingEntryInput in) {
        Long permitId = parseId(in.permitId());
        // FOR NO KEY UPDATE: blocks a second recorder, but still lets the separate transaction insert a BLOCKED entry
        // (its foreign key check needs a KEY SHARE lock on the permit row).
        PermitRow permit = loadPermit(permitId, true);
        if (!"ACTIVE".equals(permit.status())) {
            throw new ApiException(QuotaErrorCode.PERMIT_NOT_ACTIVE, "Permit " + permit.reference() + " is " + permit.status().toLowerCase(Locale.ROOT));
        }
        SpeciesRow species = speciesOnPermit(permitId, in.species());
        if (in.logCount() < 1) {
            throw new ApiException(QuotaErrorCode.INVALID_INPUT, "Log count must be a whole number of 1 or more");
        }
        BigDecimal volume = m3(in.volumeM3());
        if (volume.signum() <= 0) {
            throw new ApiException(QuotaErrorCode.INVALID_INPUT, "Volume must be more than 0 m³");
        }
        LocalDate today = CompanyClock.today();
        if (in.fellingDate().isAfter(today) || (permit.validFrom() != null && in.fellingDate().isBefore(permit.validFrom()))) {
            throw new ApiException(QuotaErrorCode.INVALID_INPUT, "The felling date is outside the permit's period");
        }
        if (in.fellingDate().isAfter(permit.validUntil())) {
            throw new ApiException(QuotaErrorCode.DOCUMENT_EXPIRED, "Permit " + permit.reference() + " had expired on " + in.fellingDate());
        }
        LicenceRef licence = licences.ref(permit.licenceId()).orElse(null);
        if (licence == null || !"ACTIVE".equals(licence.status()) || licence.expiryDate() == null
                || licence.expiryDate().isBefore(in.fellingDate()) || licence.expiryDate().isBefore(today)) {
            throw new ApiException(QuotaErrorCode.DOCUMENT_EXPIRED, "The company licence of permit " + permit.reference() + " is not valid");
        }

        BigDecimal permitLeft = permit.allocatedM3().subtract(permit.usedM3()).max(BigDecimal.ZERO);
        if (in.expectedPermitVersion() != null && in.expectedPermitVersion() != permit.version()) {
            throw new ApiException(QuotaErrorCode.QUOTA_CHANGED,
                    "The quota changed while you were entering this record. Check the new balance and try again.",
                    Map.of("availableM3", permitLeft));
        }
        BigDecimal available = species.quotaM3() == null ? permitLeft : permitLeft.min(species.quotaM3().subtract(species.usedM3()).max(BigDecimal.ZERO));
        try {
            PermitQuotaRule.check(null, 0, permit.allocatedM3(), permit.usedM3(), 0, volume);
            PermitQuotaRule.check(null, 0, species.quotaM3(), species.usedM3(), 0, volume);
        } catch (BusinessRuleViolation ex) {
            QuotaErrorCode code = available.signum() == 0 ? QuotaErrorCode.QUOTA_EXHAUSTED : QuotaErrorCode.QUOTA_EXCEEDED;
            String message = available.signum() == 0
                    ? "Permit " + permit.reference() + " has no quota left. Felling record cannot be submitted."
                    : "Exceeds available quota by " + volume.subtract(available).toPlainString() + " m³. Felling record cannot be submitted.";
            separateTransaction.executeWithoutResult(tx -> logBlocked(permit, species, in, volume, available, code, message));
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("availableM3", available);
            details.put("requestedM3", volume);
            throw new ApiException(code, message, details);
        }

        Long me = CurrentUser.idOrNull();
        BigDecimal remainingAfter = permitLeft.subtract(volume);
        Long entryId = jdbc.queryForObject("""
                INSERT INTO licence.felling_entries (permit_id, species_id, volume_m3, felled_on, reference, log_count, remaining_after_m3,
                                                     status, recorded_by, recorded_at, created_by, updated_by)
                VALUES (:permit, :species, :volume, :date, :ref, :logs, :remaining, 'APPROVED', :me, now(), :me, :me) RETURNING id
                """, new MapSqlParameterSource("permit", permitId).addValue("species", species.id()).addValue("volume", volume)
                .addValue("date", in.fellingDate()).addValue("ref", references.next("FEL")).addValue("logs", in.logCount())
                .addValue("remaining", remainingAfter).addValue("me", me), Long.class);
        jdbc.update("""
                UPDATE licence.permit_species_quotas SET used_m3 = used_m3 + :volume, updated_at = now(), version = version + 1
                 WHERE permit_id = :permit AND species_id = :species
                """, new MapSqlParameterSource("volume", volume).addValue("permit", permitId).addValue("species", species.id()));
        jdbc.update("UPDATE licence.felling_permits SET updated_at = now(), version = version + 1 WHERE id = :id",
                new MapSqlParameterSource("id", permitId));
        Map<String, Object> audited = new LinkedHashMap<>();
        audited.put("permit", permit.reference());
        audited.put("species", species.name());
        audited.put("fellingDate", in.fellingDate().toString());
        audited.put("logCount", in.logCount());
        audited.put("volumeM3", volume);
        audited.put("remainingAfterM3", remainingAfter);
        audit.record("CREATE", TABLE, entryId, null, audited);
        warnWhenNearlyUsed(permit, volume);
        return new RecordFellingResponse(entry(entryId), permit(permitId));
    }

    private void logBlocked(PermitRow permit, SpeciesRow species, FellingEntryInput in, BigDecimal volume, BigDecimal available,
            QuotaErrorCode code, String message) {
        Long me = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO licence.felling_entries (permit_id, species_id, volume_m3, felled_on, reference, log_count, remaining_after_m3,
                                                     status, block_code, block_reason, recorded_by, recorded_at, created_by, updated_by)
                VALUES (:permit, :species, :volume, :date, :ref, :logs, :remaining, 'BLOCKED', :code, :reason, :me, now(), :me, :me)
                RETURNING id
                """, new MapSqlParameterSource("permit", permit.id()).addValue("species", species.id()).addValue("volume", volume)
                .addValue("date", in.fellingDate()).addValue("ref", references.next("FEL")).addValue("logs", in.logCount())
                .addValue("remaining", available).addValue("code", code.name()).addValue("reason", message).addValue("me", me), Long.class);
        Map<String, Object> audited = new LinkedHashMap<>();
        audited.put("permit", permit.reference());
        audited.put("species", species.name());
        audited.put("volumeM3", volume);
        audited.put("availableM3", available);
        audited.put("blockCode", code.name());
        audit.record("BLOCK", TABLE, id, null, audited);
        notifications.notifyRoles("felling-blocked", "Felling blocked on " + permit.reference(), message,
                "/licence-permit/quota-tracking", TABLE, id);
    }

    private void warnWhenNearlyUsed(PermitRow permit, BigDecimal volume) {
        if (permit.allocatedM3().signum() <= 0) {
            return;
        }
        BigDecimal threshold = permit.allocatedM3().multiply(WARN_SHARE);
        BigDecimal after = permit.usedM3().add(volume);
        if (permit.usedM3().compareTo(threshold) < 0 && after.compareTo(threshold) >= 0) {
            int pct = after.multiply(BigDecimal.valueOf(100)).divide(permit.allocatedM3(), 0, RoundingMode.DOWN).intValue();
            notifications.notifyRoles("quota-used", "Permit " + permit.reference() + " is " + pct + "% used",
                    after.toPlainString() + " of " + permit.allocatedM3().toPlainString() + " m³ felled.", "/licence-permit/quota-tracking",
                    "licence.felling_permits", permit.id());
        }
    }

    // ---- rows ---------------------------------------------------------------------------------------------------

    private record PermitRow(Long id, String reference, Long licenceId, String siteName, BigDecimal allocatedM3, BigDecimal usedM3,
            String status, LocalDate validFrom, LocalDate validUntil, long version) {
    }

    private record SpeciesRow(Long id, String name, BigDecimal quotaM3, BigDecimal usedM3) {
    }

    private PermitRow loadPermit(Long id, boolean lock) {
        if (lock) {
            List<Long> locked = jdbc.queryForList("SELECT id FROM licence.felling_permits WHERE id = :id FOR NO KEY UPDATE",
                    new MapSqlParameterSource("id", id), Long.class);
            if (locked.isEmpty()) {
                throw new ApiException(QuotaErrorCode.INVALID_INPUT, "Permit not found");
            }
        }
        return jdbc.query(PERMIT_COLUMNS + " WHERE p.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> permitRow(rs)).stream()
                .findFirst().orElseThrow(() -> lock ? new ApiException(QuotaErrorCode.INVALID_INPUT, "Permit not found")
                        : new ApiException(PlatformErrorCode.NOT_FOUND, "Felling permit " + id + " was not found"));
    }

    private SpeciesRow speciesOnPermit(Long permitId, String species) {
        String key = species.trim().toLowerCase(Locale.ROOT);
        return jdbc.query("""
                SELECT sp.id, sp.common_name, q.quota_m3, q.used_m3 FROM licence.permit_species_quotas q
                  JOIN admin.species sp ON sp.id = q.species_id
                 WHERE q.permit_id = :permit AND (lower(sp.common_name) = :k OR lower(sp.code) = :k)
                """, new MapSqlParameterSource("permit", permitId).addValue("k", key), (rs, i) -> new SpeciesRow(rs.getLong("id"),
                rs.getString("common_name"), rs.getBigDecimal("quota_m3"), m3(rs.getBigDecimal("used_m3")))).stream().findFirst()
                .orElseThrow(() -> new ApiException(QuotaErrorCode.INVALID_INPUT, "Species " + species.trim() + " is not allowed on this permit"));
    }

    private static PermitRow permitRow(ResultSet rs) throws SQLException {
        return new PermitRow(rs.getLong("id"), rs.getString("permit_no"), rs.getLong("licence_id"), rs.getString("site_name"),
                m3(rs.getBigDecimal("total_quota_m3")), m3(rs.getBigDecimal("used_m3")), rs.getString("status"),
                rs.getObject("valid_from", LocalDate.class), rs.getObject("expires_on", LocalDate.class), rs.getLong("version"));
    }

    private static QuotaPermitView permit(ResultSet rs) throws SQLException {
        PermitRow r = permitRow(rs);
        return new QuotaPermitView(String.valueOf(r.id()), r.reference(), r.siteName(), List.of(), r.allocatedM3(), r.usedM3(),
                r.allocatedM3().subtract(r.usedM3()).max(BigDecimal.ZERO), r.status(), r.validFrom(), r.validUntil(), r.version(), List.of());
    }

    private QuotaPermitView withSpecies(PermitRow r) {
        return withSpecies(new QuotaPermitView(String.valueOf(r.id()), r.reference(), r.siteName(), List.of(), r.allocatedM3(), r.usedM3(),
                r.allocatedM3().subtract(r.usedM3()).max(BigDecimal.ZERO), r.status(), r.validFrom(), r.validUntil(), r.version(), List.of()));
    }

    private QuotaPermitView withSpecies(QuotaPermitView v) {
        List<QuotaPermitView.SpeciesQuota> quotas = jdbc.query("""
                SELECT sp.common_name, q.quota_m3, q.used_m3 FROM licence.permit_species_quotas q JOIN admin.species sp ON sp.id = q.species_id
                 WHERE q.permit_id = :id ORDER BY q.id
                """, new MapSqlParameterSource("id", Long.valueOf(v.id())), (rs, i) -> new QuotaPermitView.SpeciesQuota(
                rs.getString("common_name"), rs.getBigDecimal("quota_m3") == null ? null : m3(rs.getBigDecimal("quota_m3")),
                m3(rs.getBigDecimal("used_m3"))));
        return new QuotaPermitView(v.id(), v.reference(), v.siteName(), quotas.stream().map(QuotaPermitView.SpeciesQuota::species).toList(),
                v.allocatedM3(), v.usedM3(), v.remainingM3(), v.status(), v.validFrom(), v.validUntil(), v.version(), quotas);
    }

    private PageResponse<FellingEntryView> entryPage(PageQuery page, String where, MapSqlParameterSource p) {
        Long total = jdbc.queryForObject("SELECT count(*) FROM licence.felling_entries e WHERE " + where, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<FellingEntryView> rows = jdbc.query(ENTRY_COLUMNS + " WHERE " + where + " ORDER BY e.recorded_at DESC, e.id DESC LIMIT :limit OFFSET :offset",
                p, (rs, i) -> entry(rs));
        return new PageResponse<>(rows, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    private FellingEntryView entry(Long id) {
        return jdbc.queryForObject(ENTRY_COLUMNS + " WHERE e.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> entry(rs));
    }

    private static FellingEntryView entry(ResultSet rs) throws SQLException {
        return new FellingEntryView(String.valueOf(rs.getLong("id")), rs.getString("reference"), String.valueOf(rs.getLong("permit_id")),
                rs.getString("permit_no"), rs.getObject("felled_on", LocalDate.class), rs.getString("site_name"), rs.getString("species"),
                rs.getObject("log_count", Integer.class), m3(rs.getBigDecimal("volume_m3")),
                rs.getBigDecimal("remaining_after_m3") == null ? null : m3(rs.getBigDecimal("remaining_after_m3")), rs.getString("status"),
                rs.getString("block_reason"), rs.getString("block_code"), rs.getString("full_name") == null ? "System" : rs.getString("full_name"),
                rs.getTimestamp("recorded_at").toInstant());
    }

    private static Long parseId(String id) {
        try {
            return Long.valueOf(id.trim());
        } catch (NumberFormatException ex) {
            throw new ApiException(QuotaErrorCode.INVALID_INPUT, "Permit not found");
        }
    }

    private static BigDecimal m3(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(3) : value.setScale(3, RoundingMode.HALF_UP);
    }
}
