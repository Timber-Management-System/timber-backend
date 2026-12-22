package lk.timbertrack.licence.fr08_transport_permit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService;
import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br03_log_traceability.LogTraceabilityRule;
import lk.timbertrack.businessrules.br04_transport_permit.TransportPermitRule;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr05_felling_permit.service.FellingPermitService;
import lk.timbertrack.licence.fr05_felling_permit.service.FellingPermitService.PermitRef;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportAdjustmentRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportFormOptions;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitInput;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-08 transport permits. Timber only moves under a valid transport permit (BR-04) issued against an ACTIVE felling
 * permit (BR-06), and the permit lists the QR-tagged logs it covers (BR-03). A permit is recorded as a DRAFT, sent for
 * approval (PENDING, approved by someone else: BR-07) or, for a user with the APPROVE permission, recorded as already
 * issued by the authority (ACTIVE). Dispatching a trip moves it to IN_TRANSIT. Nothing is deleted: log list edits on
 * unapproved permits deactivate old link rows, changes after approval are adjustments with a reason (BR-09), and a
 * permit past its last day becomes EXPIRED.
 */
@Service
public class TransportPermitService {

    /** A transport permit as other modules need it (FR-20 trips, FR-21 delivery). */
    public record TransportRef(Long id, String permitNo, Long fellingPermitId, String status, LocalDate validTo, BigDecimal volumeM3) {
    }

    public static final String TABLE = "licence.transport_permits";
    public static final int REASON_MIN = 10;
    private static final List<String> OPEN = List.of("PENDING", "ACTIVE", "IN_TRANSIT");

    private static final String COLUMNS = """
            SELECT t.id, t.permit_no, t.scope, t.consignment_ref, t.delivery_note_ref, t.felling_permit_id, fp.permit_no AS parent_no,
                   fp.volume_method, t.vehicle_and_route, t.driver_name, COALESCE(t.volume_m3, t.max_m3) AS volume_m3, t.max_logs,
                   t.scheduled_trips, t.completed_trips, t.document_name, t.issued_on, t.valid_from, t.valid_to, t.status,
                   t.decision_reason, t.created_by, t.updated_at, t.version
              FROM licence.transport_permits t
              JOIN licence.felling_permits fp ON fp.id = t.felling_permit_id
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final FellingPermitService fellingPermits;
    private final VolumeSettingService volumeSettings;
    private final ObjectMapper objectMapper;

    public TransportPermitService(NamedParameterJdbcTemplate jdbc, AuditService audit, FellingPermitService fellingPermits,
            VolumeSettingService volumeSettings, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.fellingPermits = fellingPermits;
        this.volumeSettings = volumeSettings;
        this.objectMapper = objectMapper;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResponse<TransportPermitView> list(PageQuery page, String status, String parent) {
        return list(page, status, parent, null);
    }

    /** Filters: q (permit, felling permit, delivery note, consignment, vehicle, driver), status, parent, scope. */
    @Transactional(readOnly = true)
    public PageResponse<TransportPermitView> list(PageQuery page, String status, String parent, String scope) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>(List.of("TRUE"));
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(t.permit_no ILIKE :q OR fp.permit_no ILIKE :q OR t.delivery_note_ref ILIKE :q OR t.consignment_ref ILIKE :q "
                    + "OR t.vehicle_and_route ILIKE :q OR t.driver_name ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (status != null && !status.isBlank()) {
            where.add("t.status = :status");
            p.addValue("status", status.trim().toUpperCase(Locale.ROOT));
        }
        if (parent != null && !parent.isBlank()) {
            where.add("upper(fp.permit_no) = upper(:parent)");
            p.addValue("parent", parent.trim());
        }
        if (scope != null && !scope.isBlank()) {
            where.add("t.scope = :scope");
            p.addValue("scope", scope.trim().toUpperCase(Locale.ROOT));
        }
        String filter = " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM licence.transport_permits t JOIN licence.felling_permits fp ON fp.id = t.felling_permit_id"
                + filter, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(COLUMNS + filter + " ORDER BY t.created_at DESC, t.id DESC LIMIT :limit OFFSET :offset", p, (rs, i) -> row(rs));
        return new PageResponse<>(rows.stream().map(this::view).toList(), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public TransportPermitView get(Long id) {
        return view(load(id));
    }

    @Transactional(readOnly = true)
    public TransportFormOptions formOptions() {
        List<TransportFormOptions.ParentPermit> parents = jdbc.query("""
                SELECT p.permit_no, COALESCE(s.name, s.site_code) AS site_name, COALESCE(p.total_quota_m3, 0) AS quota,
                       (SELECT string_agg(sp.common_name, ', ' ORDER BY q.id) FROM licence.permit_species_quotas q
                          JOIN admin.species sp ON sp.id = q.species_id WHERE q.permit_id = p.id) AS species,
                       (SELECT COALESCE(sum(e.volume_m3), 0) FROM licence.felling_entries e WHERE e.permit_id = p.id AND e.status = 'APPROVED') AS used
                  FROM licence.felling_permits p LEFT JOIN site.sites s ON s.id = p.site_id
                 WHERE p.status = 'ACTIVE' AND p.expires_on >= :today
                 ORDER BY p.permit_no
                """, new MapSqlParameterSource("today", CompanyClock.today()), (rs, i) -> {
            BigDecimal quota = m3(rs.getBigDecimal("quota"));
            BigDecimal left = quota.subtract(m3(rs.getBigDecimal("used"))).max(BigDecimal.ZERO);
            String species = rs.getString("species") == null ? "" : rs.getString("species");
            String site = rs.getString("site_name") == null ? "" : rs.getString("site_name");
            String label = rs.getString("permit_no") + " · " + site + " (" + species + " · " + left.stripTrailingZeros().toPlainString()
                    + " m³ quota left)";
            return new TransportFormOptions.ParentPermit(rs.getString("permit_no"), label, site, species, quota, left);
        });
        List<TransportFormOptions.Log> logs = jdbc.query("""
                SELECT l.log_no, p.permit_no, sp.common_name, l.length_m, l.small_end_cm, l.volume_m3
                  FROM felling.logs l
                  JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                  LEFT JOIN felling.work_orders wo ON wo.id = ft.work_order_id
                  JOIN licence.felling_permits p ON p.id = COALESCE(ft.permit_id, wo.permit_id)
                  LEFT JOIN admin.species sp ON sp.id = l.species_id
                 WHERE l.status = 'ACTIVE' AND p.status = 'ACTIVE'
                   AND NOT EXISTS (SELECT 1 FROM licence.transport_permit_logs tl JOIN licence.transport_permits t ON t.id = tl.transport_permit_id
                                    WHERE tl.log_id = l.id AND tl.active = true AND t.status IN (:open))
                 ORDER BY p.permit_no, l.log_no
                """, new MapSqlParameterSource("open", OPEN), (rs, i) -> new TransportFormOptions.Log(rs.getString("log_no"),
                rs.getString("permit_no"), rs.getString("common_name"), rs.getBigDecimal("length_m"), rs.getBigDecimal("small_end_cm"),
                rs.getBigDecimal("volume_m3") == null ? null : m3(rs.getBigDecimal("volume_m3"))));
        return new TransportFormOptions(parents, logs);
    }

    // ---- recording ----------------------------------------------------------------------------------------------

    @Transactional
    public TransportPermitView create(TransportPermitInput in) {
        Resolved r = resolve(in, null);
        String status = statusFor(in);
        Long me = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO licence.transport_permits (permit_no, felling_permit_id, scope, consignment_ref, delivery_note_ref, vehicle_and_route,
                    driver_name, volume_m3, max_m3, max_logs, scheduled_trips, valid_from, valid_to, issued_on, document_name, status, approved_at,
                    decision_reason, created_by, updated_by)
                VALUES (:no, :parent, :scope, :ref, :note, :vehicle, :driver, :volume, :volume, :logs, :trips, :from, :to, :issued, :document, :status,
                    CASE WHEN CAST(:status AS text) = 'ACTIVE' THEN now() END, :decision, :me, :me)
                RETURNING id
                """, params(in, r, status).addValue("me", me), Long.class);
        writeLogs(id, r);
        record(id, "CREATE", describe(in, status), null, fields(in, r, status));
        return get(id);
    }

    @Transactional
    public TransportPermitView update(Long id, TransportPermitInput in) {
        Row before = loadForUpdate(id);
        if (!"DRAFT".equals(before.status()) && !"PENDING".equals(before.status())) {
            throw new ApiException(TransportPermitErrorCode.NOT_EDITABLE, "A " + before.status() + " permit can't be edited. Log an adjustment instead.");
        }
        if (in.draft() && !"DRAFT".equals(before.status())) {
            throw new ApiException(TransportPermitErrorCode.NOT_EDITABLE, "A permit waiting for approval can't go back to draft");
        }
        checkVersion(in.version(), before.version());
        Resolved r = resolve(in, id);
        String status = statusFor(in);
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE licence.transport_permits
                   SET permit_no = :no, felling_permit_id = :parent, scope = :scope, consignment_ref = :ref, delivery_note_ref = :note,
                       vehicle_and_route = :vehicle, driver_name = :driver, volume_m3 = :volume, max_m3 = :volume, max_logs = :logs,
                       scheduled_trips = :trips, valid_from = :from, valid_to = :to, issued_on = :issued, document_name = :document, status = :status,
                       approved_at = CASE WHEN CAST(:status AS text) = 'ACTIVE' THEN now() END, decision_reason = :decision,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, params(in, r, status).addValue("me", me).addValue("id", id));
        // BR-09: never DELETE (timber_app has SELECT, INSERT and UPDATE only). Deactivate previous log links, then reactivate/insert current ones.
        jdbc.update("""
                UPDATE licence.transport_permit_logs
                   SET active = false, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE transport_permit_id = :id AND active = true
                """, new MapSqlParameterSource("id", id).addValue("me", me));
        writeLogs(id, r);
        String action = in.draft() ? "updated the draft." : "ACTIVE".equals(status) ? "updated and issued the permit." : "updated and sent the permit for approval.";
        record(id, "UPDATE", action, null, fields(in, r, status));
        return get(id);
    }

    // ---- decisions ----------------------------------------------------------------------------------------------

    @Transactional
    public TransportPermitView approve(Long id, String reason) {
        return approve(id, reason, null);
    }

    @Transactional
    public TransportPermitView approve(Long id, String reason, Long expectedVersion) {
        Row t = loadForUpdate(id);
        checkVersion(expectedVersion, t.version());
        if (!"PENDING".equals(t.status())) {
            throw new ApiException(TransportPermitErrorCode.ALREADY_DECIDED, "Permit " + t.permitNo() + " is " + t.status() + ", not waiting for approval");
        }
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(t.createdById(), me);
        PermitRef parent = fellingPermits.requireActiveOn(t.parentId(), CompanyClock.today());
        checkExpiry(t.validTo(), parent);
        jdbc.update("""
                UPDATE licence.transport_permits
                   SET status = 'ACTIVE', approved_by = :me, approved_at = now(), decision_reason = :reason, issued_on = COALESCE(issued_on, :today),
                       valid_from = COALESCE(valid_from, :today), updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("me", me).addValue("reason", blankToNull(reason)).addValue("today", CompanyClock.today())
                .addValue("id", id));
        record(id, "APPROVE", "approved and activated the permit.", blankToNull(reason), Map.of("permitNo", t.permitNo(), "status", "ACTIVE"));
        return get(id);
    }

    @Transactional
    public TransportPermitView reject(Long id, String reason) {
        return reject(id, reason, null);
    }

    @Transactional
    public TransportPermitView reject(Long id, String reason, Long expectedVersion) {
        Row t = loadForUpdate(id);
        checkVersion(expectedVersion, t.version());
        if (!"PENDING".equals(t.status())) {
            throw new ApiException(TransportPermitErrorCode.ALREADY_DECIDED, "Permit " + t.permitNo() + " is " + t.status() + ", not waiting for approval");
        }
        requireReason(reason);
        jdbc.update("""
                UPDATE licence.transport_permits SET status = 'REJECTED', decision_reason = :reason, updated_at = now(), updated_by = :me,
                       version = version + 1 WHERE id = :id
                """, new MapSqlParameterSource("reason", reason.trim()).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        record(id, "REJECT", "rejected the permit.", reason.trim(), Map.of("permitNo", t.permitNo(), "status", "REJECTED"));
        return get(id);
    }

    @Transactional
    public TransportPermitView dispatch(Long id) {
        return dispatch(id, null);
    }

    /** One trip leaves. Per trip: once, while ACTIVE. Per consignment: until every scheduled trip has gone. BR-06: not after the last day. */
    @Transactional
    public TransportPermitView dispatch(Long id, Long expectedVersion) {
        Row t = loadForUpdate(id);
        checkVersion(expectedVersion, t.version());
        boolean perTrip = "PER_TRIP".equals(t.scope());
        boolean allowed = perTrip ? "ACTIVE".equals(t.status())
                : ("ACTIVE".equals(t.status()) || "IN_TRANSIT".equals(t.status())) && t.completedTrips() < t.scheduledTrips();
        if (!allowed) {
            throw new ApiException(TransportPermitErrorCode.NOT_DISPATCHABLE, "Permit " + t.permitNo() + " has no trip left to dispatch");
        }
        LocalDate today = CompanyClock.today();
        if (t.validTo() == null || t.validTo().isBefore(today) || (t.validFrom() != null && today.isBefore(t.validFrom()))) {
            throw new BusinessRuleViolation(BusinessRuleCode.PERMIT_NOT_VALID, "transport permit " + t.permitNo() + " expired on " + t.validTo());
        }
        int trip = t.completedTrips() + 1;
        jdbc.update("""
                UPDATE licence.transport_permits SET status = 'IN_TRANSIT', completed_trips = :trip, updated_at = now(), updated_by = :me,
                       version = version + 1 WHERE id = :id
                """, new MapSqlParameterSource("trip", trip).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        String action = perTrip
                ? "dispatched " + nonBlank(t.vehicleAndRoute(), "the vehicle") + " into transit (Delivery Note " + nonBlank(t.deliveryNoteRef(), "-") + ")."
                : "dispatched trip " + trip + " of " + t.scheduledTrips() + " under " + nonBlank(t.consignmentRef(), t.permitNo())
                        + " (Delivery Note " + nonBlank(t.deliveryNoteRef(), "-") + ").";
        record(id, "DISPATCH", action, null, Map.of("permitNo", t.permitNo(), "status", "IN_TRANSIT", "completedTrips", trip));
        return get(id);
    }

    /** BR-09: a logged correction with a reason, optionally of the volume. */
    @Transactional
    public TransportPermitView adjust(Long id, TransportAdjustmentRequest in) {
        Row t = loadForUpdate(id);
        checkVersion(in.version(), t.version());
        requireReason(in.reason());
        BigDecimal volume = in.volumeM3() != null && in.volumeM3().signum() > 0 ? m3(in.volumeM3()) : t.volumeM3();
        String change = volume != null && t.volumeM3() != null && volume.compareTo(t.volumeM3()) != 0
                ? " (Volume adjusted from " + t.volumeM3().toPlainString() + " m³ to " + volume.toPlainString() + " m³)" : "";
        jdbc.update("""
                UPDATE licence.transport_permits
                   SET volume_m3 = :volume, max_m3 = :volume, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("volume", volume).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("permitNo", t.permitNo());
        value.put("fromVolumeM3", t.volumeM3());
        value.put("toVolumeM3", volume);
        record(id, "ADJUST", "logged BR-09 adjustment" + change + ": " + in.reason().trim(), in.reason().trim(), value);
        return get(id);
    }

    /** Nightly (with the felling permit job): PENDING, ACTIVE and IN_TRANSIT permits past their last day become EXPIRED. */
    @Transactional
    public int expireLapsed() {
        List<Map<String, Object>> expiredRows = jdbc.queryForList("""
                UPDATE licence.transport_permits SET status = 'EXPIRED', updated_at = now(), version = version + 1
                 WHERE status IN (:open) AND valid_to < :today RETURNING id, permit_no
                """, new MapSqlParameterSource("open", OPEN).addValue("today", CompanyClock.today()));
        for (Map<String, Object> row : expiredRows) {
            Long id = ((Number) row.get("id")).longValue();
            String permitNo = String.valueOf(row.get("permit_no"));
            record(id, "EXPIRE", "expired: the last valid day has passed (BR-06).", null, Map.of("permitNo", permitNo, "status", "EXPIRED"));
        }
        return expiredRows.size();
    }

    // ---- for other modules --------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<TransportRef> byNumber(String permitNo) {
        return jdbc.query(COLUMNS + " WHERE upper(t.permit_no) = upper(:no)", new MapSqlParameterSource("no", permitNo == null ? "" : permitNo.trim()),
                (rs, i) -> ref(row(rs))).stream().findFirst();
    }

    /** BR-04: timber moves only under an ACTIVE or IN_TRANSIT permit that is valid on {@code onDate}. */
    @Transactional(readOnly = true)
    public TransportRef requireUsable(Long id, LocalDate onDate) {
        Row t = load(id);
        LocalDate day = onDate == null ? CompanyClock.today() : onDate;
        if (!"ACTIVE".equals(t.status()) && !"IN_TRANSIT".equals(t.status())) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRANSPORT_PERMIT_INVALID, "transport permit " + t.permitNo() + " is " + t.status());
        }
        if (t.validTo() == null || t.validTo().isBefore(day) || (t.validFrom() != null && day.isBefore(t.validFrom()))) {
            throw new BusinessRuleViolation(BusinessRuleCode.TRANSPORT_PERMIT_INVALID, "transport permit " + t.permitNo() + " expired on " + t.validTo());
        }
        return ref(t);
    }

    /** BR-04: full trip departure check (status, dates, volume limit and log count limit) via {@link TransportPermitRule}. */
    @Transactional(readOnly = true)
    public TransportRef checkForTrip(Long id, LocalDate onDate, BigDecimal loadedM3, int logCount) {
        Row t = load(id);
        LocalDate day = onDate == null ? CompanyClock.today() : onDate;
        String effectiveStatus = "IN_TRANSIT".equals(t.status()) && "PER_CONSIGNMENT".equals(t.scope())
                && t.completedTrips() < t.scheduledTrips() ? "ACTIVE" : t.status();
        TransportPermitRule.check(effectiveStatus, t.validFrom(), t.validTo(), day, t.volumeM3(), loadedM3, t.maxLogs(), logCount);
        return ref(t);
    }

    // ---- checks -------------------------------------------------------------------------------------------------

    private record Resolved(String permitNo, PermitRef parent, List<Long> logIds, String scope, int trips, LocalDate expiry) {
    }

    private static void checkVersion(Long expected, long actual) {
        if (expected != null && expected != actual) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This permit was changed by someone else. Reload it and try again.");
        }
    }

    private String statusFor(TransportPermitInput in) {
        if (in.draft()) {
            return "DRAFT";
        }
        if (in.issueImmediately()) {
            String authority = Permissions.authority(Area.LICENCES_PERMITS, Action.APPROVE);
            boolean canIssue = CurrentUser.get().map(u -> u.getAuthorities().stream().anyMatch(a -> authority.equals(a.getAuthority())))
                    .orElse(false);
            if (!canIssue) {
                throw new ApiException(PlatformErrorCode.FORBIDDEN, "Only a user who can approve permits can record one as already issued");
            }
            return "ACTIVE";
        }
        return "PENDING";
    }

    private Resolved resolve(TransportPermitInput in, Long selfId) {
        String permitNo = in.permitId().trim();
        Integer taken = jdbc.queryForObject("SELECT count(*) FROM licence.transport_permits WHERE lower(permit_no) = lower(:no) "
                + "AND (CAST(:self AS bigint) IS NULL OR id <> CAST(:self AS bigint))",
                new MapSqlParameterSource("no", permitNo).addValue("self", selfId), Integer.class);
        if (taken != null && taken > 0) {
            throw new ApiException(TransportPermitErrorCode.PERMIT_ID_EXISTS, "Transport permit " + permitNo + " is already recorded");
        }
        PermitRef parent = fellingPermits.byNumber(in.parentFellingPermit())
                .orElseThrow(() -> invalid("parentFellingPermit", "Felling permit " + in.parentFellingPermit().trim() + " is not recorded"));
        String scope = in.scope() == null ? "PER_TRIP" : in.scope();
        int trips = "PER_CONSIGNMENT".equals(scope) ? (in.scheduledTripsCount() == null ? 1 : in.scheduledTripsCount()) : 1;

        List<Long> logIds = new ArrayList<>();
        for (String logNo : new LinkedHashSet<>(in.logsOrEmpty())) {
            List<Map<String, Object>> found = jdbc.queryForList("""
                    SELECT l.id, l.status, l.felled_tree_id, COALESCE(ft.permit_id, wo.permit_id) AS permit_id,
                           EXISTS (SELECT 1 FROM licence.transport_permit_logs tl JOIN licence.transport_permits t ON t.id = tl.transport_permit_id
                                    WHERE tl.log_id = l.id AND tl.active = true AND t.status IN (:open)
                                      AND (CAST(:self AS bigint) IS NULL OR t.id <> CAST(:self AS bigint))) AS taken
                      FROM felling.logs l
                      LEFT JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                      LEFT JOIN felling.work_orders wo ON wo.id = ft.work_order_id
                     WHERE upper(l.log_no) = upper(:no)
                    """, new MapSqlParameterSource("no", logNo.trim()).addValue("open", OPEN).addValue("self", selfId));
            if (found.isEmpty()) {
                throw new ApiException(TransportPermitErrorCode.LOG_NOT_AVAILABLE, "Log " + logNo.trim() + " is not tagged");
            }
            Map<String, Object> log = found.get(0);
            Long felledTreeId = log.get("felled_tree_id") == null ? null : ((Number) log.get("felled_tree_id")).longValue();
            Long logPermitId = log.get("permit_id") == null ? null : ((Number) log.get("permit_id")).longValue();
            try {
                LogTraceabilityRule.check(felledTreeId, logPermitId);
            } catch (BusinessRuleViolation ex) {
                throw new ApiException(TransportPermitErrorCode.LOG_NOT_AVAILABLE, "Log " + logNo.trim() + " has an incomplete felling chain (BR-03)");
            }
            if (!parent.id().equals(logPermitId)) {
                throw new ApiException(TransportPermitErrorCode.LOG_NOT_AVAILABLE, "Log " + logNo.trim() + " was not felled under " + parent.permitNo());
            }
            if (!"ACTIVE".equals(log.get("status")) || Boolean.TRUE.equals(log.get("taken"))) {
                throw new ApiException(TransportPermitErrorCode.LOG_NOT_AVAILABLE, "Log " + logNo.trim() + " has already moved or is on another permit");
            }
            logIds.add(((Number) log.get("id")).longValue());
        }

        if (!in.draft()) {
            fellingPermits.requireActiveOn(parent.id(), CompanyClock.today());
            requireText(in.tripOrConsignmentRef(), "tripOrConsignmentRef", "Enter the trip or consignment reference");
            requireText(in.deliveryNoteRef(), "deliveryNoteRef", "Enter the delivery note reference");
            requireText(in.vehicleAndRoute(), "vehicleAndRoute", "Enter the vehicle and route");
            if ("PER_CONSIGNMENT".equals(scope) && (in.scheduledTripsCount() == null || in.scheduledTripsCount() < 2)) {
                throw invalid("scheduledTripsCount", "Per-consignment permits need at least 2 scheduled trips");
            }
            if (in.volumeM3() == null || in.volumeM3().signum() <= 0) {
                throw invalid("volumeM3", "Enter the volume in m³");
            }
            if (in.expiryDate() == null) {
                throw invalid("expiryDate", "Enter the expiry date");
            }
            checkExpiry(in.expiryDate(), parent);
        } else if (in.expiryDate() != null && parent.validUntil() != null && in.expiryDate().isAfter(parent.validUntil())) {
            throw invalid("expiryDate", "The transport permit can't outlast felling permit " + parent.permitNo() + " (" + parent.validUntil() + ")");
        }
        return new Resolved(permitNo, parent, logIds, scope, trips, in.expiryDate());
    }

    /** BR-06: valid today, and not longer than the felling permit it moves timber from. */
    private static void checkExpiry(LocalDate expiry, PermitRef parent) {
        if (expiry == null || expiry.isBefore(CompanyClock.today())) {
            throw invalid("expiryDate", "The expiry date has already passed");
        }
        if (parent.validUntil() != null && expiry.isAfter(parent.validUntil())) {
            throw invalid("expiryDate", "The transport permit can't outlast felling permit " + parent.permitNo() + " (" + parent.validUntil() + ")");
        }
    }

    private static void requireReason(String reason) {
        if (reason == null || reason.trim().length() < REASON_MIN) {
            throw new ApiException(TransportPermitErrorCode.REASON_REQUIRED, "Give a reason of at least " + REASON_MIN + " characters");
        }
    }

    private static void requireText(String value, String field, String message) {
        if (value == null || value.isBlank()) {
            throw invalid(field, message);
        }
    }

    private static ApiException invalid(String field, String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, field + ": " + message);
    }

    // ---- writing ------------------------------------------------------------------------------------------------

    private MapSqlParameterSource params(TransportPermitInput in, Resolved r, String status) {
        LocalDate today = CompanyClock.today();
        return new MapSqlParameterSource("no", r.permitNo()).addValue("parent", r.parent().id()).addValue("scope", r.scope())
                .addValue("ref", blankToNull(in.tripOrConsignmentRef())).addValue("note", blankToNull(in.deliveryNoteRef()))
                .addValue("vehicle", blankToNull(in.vehicleAndRoute())).addValue("driver", blankToNull(in.driverName()))
                .addValue("volume", in.volumeM3() == null ? null : m3(in.volumeM3())).addValue("logs", r.logIds().isEmpty() ? null : r.logIds().size())
                .addValue("trips", r.trips()).addValue("from", "DRAFT".equals(status) ? null : today).addValue("to", r.expiry())
                .addValue("issued", "DRAFT".equals(status) ? null : today).addValue("document", blankToNull(in.documentName()))
                .addValue("status", status).addValue("decision", "ACTIVE".equals(status) ? "Recorded as issued by the authority" : null);
    }

    private void writeLogs(Long id, Resolved r) {
        Long me = CurrentUser.idOrNull();
        for (Long log : r.logIds()) {
            jdbc.update("""
                    INSERT INTO licence.transport_permit_logs (transport_permit_id, log_id, volume_m3, active, created_by, updated_by)
                    SELECT :id, l.id, l.volume_m3, true, :me, :me FROM felling.logs l WHERE l.id = :log
                    ON CONFLICT (transport_permit_id, log_id) DO UPDATE
                       SET active = true, volume_m3 = EXCLUDED.volume_m3, updated_at = now(), updated_by = :me,
                           version = licence.transport_permit_logs.version + 1
                    """, new MapSqlParameterSource("id", id).addValue("log", log).addValue("me", me));
        }
    }

    private void record(Long id, String auditAction, String text, String reason, Map<String, Object> extra) {
        Map<String, Object> value = new LinkedHashMap<>(extra);
        value.put("action", text);
        value.put("reason", reason);
        audit.record(auditAction, TABLE, id, null, value);
    }

    private static String describe(TransportPermitInput in, String status) {
        String scope = "PER_CONSIGNMENT".equals(in.scope()) ? "Per Consignment" : "Per Trip";
        String parent = in.parentFellingPermit().trim();
        return switch (status) {
            case "DRAFT" -> "saved " + scope + " permit draft against " + parent + ".";
            case "ACTIVE" -> "issued " + scope + " permit against " + parent + " (Delivery Note " + nonBlank(in.deliveryNoteRef(), "-") + ").";
            default -> "submitted " + scope + " permit against " + parent + " for approval.";
        };
    }

    private static Map<String, Object> fields(TransportPermitInput in, Resolved r, String status) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("permitNo", r.permitNo());
        m.put("permitId", r.permitNo());
        m.put("parentFellingPermit", r.parent().permitNo());
        m.put("scope", r.scope());
        m.put("volumeM3", in.volumeM3());
        m.put("logs", in.logsOrEmpty());
        m.put("expiryDate", r.expiry() == null ? null : r.expiry().toString());
        m.put("status", status);
        return m;
    }

    // ---- views --------------------------------------------------------------------------------------------------

    private record Row(Long id, String permitNo, String scope, String consignmentRef, String deliveryNoteRef, Long parentId, String parentNo,
            String volumeMethod, String vehicleAndRoute, String driverName, BigDecimal volumeM3, Integer maxLogs, int scheduledTrips,
            int completedTrips, String documentName, LocalDate issuedOn, LocalDate validFrom, LocalDate validTo, String status,
            String decisionReason, Long createdById, Instant updatedAt, long version) {
    }

    private Row load(Long id) {
        return jdbc.query(COLUMNS + " WHERE t.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> row(rs)).stream().findFirst()
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Transport permit " + id + " was not found"));
    }

    private Row loadForUpdate(Long id) {
        return jdbc.query(COLUMNS + " WHERE t.id = :id FOR UPDATE OF t", new MapSqlParameterSource("id", id), (rs, i) -> row(rs)).stream().findFirst()
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Transport permit " + id + " was not found"));
    }

    private static Row row(ResultSet rs) throws SQLException {
        return new Row(rs.getLong("id"), rs.getString("permit_no"), rs.getString("scope"), rs.getString("consignment_ref"),
                rs.getString("delivery_note_ref"), rs.getLong("felling_permit_id"), rs.getString("parent_no"), rs.getString("volume_method"),
                rs.getString("vehicle_and_route"), rs.getString("driver_name"),
                rs.getBigDecimal("volume_m3") == null ? null : m3(rs.getBigDecimal("volume_m3")), rs.getObject("max_logs", Integer.class),
                rs.getInt("scheduled_trips"), rs.getInt("completed_trips"), rs.getString("document_name"),
                rs.getObject("issued_on", LocalDate.class), rs.getObject("valid_from", LocalDate.class),
                rs.getObject("valid_to", LocalDate.class), rs.getString("status"), rs.getString("decision_reason"),
                rs.getObject("created_by", Long.class), rs.getTimestamp("updated_at").toInstant(), rs.getLong("version"));
    }

    private TransportPermitView view(Row t) {
        List<TransportFormOptions.Log> logs = jdbc.query("""
                SELECT l.log_no, sp.common_name, l.length_m, l.small_end_cm, COALESCE(tl.volume_m3, l.volume_m3) AS volume_m3
                  FROM licence.transport_permit_logs tl JOIN felling.logs l ON l.id = tl.log_id LEFT JOIN admin.species sp ON sp.id = l.species_id
                 WHERE tl.transport_permit_id = :id AND tl.active = true ORDER BY l.log_no
                """, new MapSqlParameterSource("id", t.id()), (rs, i) -> new TransportFormOptions.Log(rs.getString("log_no"), t.parentNo(),
                rs.getString("common_name"), rs.getBigDecimal("length_m"), rs.getBigDecimal("small_end_cm"),
                rs.getBigDecimal("volume_m3") == null ? null : m3(rs.getBigDecimal("volume_m3"))));
        List<String> logIds = logs.stream().map(TransportFormOptions.Log::logId).toList();
        return new TransportPermitView(String.valueOf(t.id()), t.permitNo(), t.scope(), t.consignmentRef(), t.deliveryNoteRef(), t.parentNo(),
                t.vehicleAndRoute(), t.driverName(), t.volumeM3() == null ? BigDecimal.ZERO.setScale(3) : t.volumeM3(), logs.size(), logIds, logs,
                summary(logs, t.volumeMethod()), t.scheduledTrips(), t.completedTrips(), t.documentName(), t.issuedOn(), t.validTo(),
                hoursLeft(t.validTo()), t.status(), t.decisionReason(), trail(t.id()), t.updatedAt(), t.version());
    }

    private String summary(List<TransportFormOptions.Log> logs, String volumeMethod) {
        if (logs.isEmpty()) {
            return "No QR-tagged logs listed";
        }
        String species = logs.get(0).species() == null ? "" : logs.get(0).species() + " ";
        String range = logs.size() == 1 ? logs.get(0).logId() : logs.get(0).logId() + " to " + logs.get(logs.size() - 1).logId();
        String method = volumeMethod == null ? volumeSettings.current().method().name() : volumeMethod;
        String bark = "OVER_BARK".equals(volumeSettings.current().barkBasis()) ? "over-bark" : "under-bark";
        return range + " (" + logs.size() + " QR-tagged " + species + "logs, " + method.charAt(0) + method.substring(1).toLowerCase(Locale.ROOT)
                + " " + bark + ")";
    }

    /** Hours until the end of the expiry day in Colombo; 0 once it has passed. */
    private static Long hoursLeft(LocalDate validTo) {
        if (validTo == null) {
            return null;
        }
        Instant end = validTo.plusDays(1).atStartOfDay(CompanyClock.ZONE).toInstant();
        long minutes = Duration.between(Instant.now(), end).toMinutes();
        return Math.max(0, Math.round(minutes / 60.0));
    }

    private List<TransportPermitView.AuditEntry> trail(Long id) {
        return jdbc.query("""
                SELECT a.id, a.at, a.new_value::text AS nv, u.full_name
                  FROM admin.audit_log a LEFT JOIN auth.users u ON u.id = a.user_id
                 WHERE a.entity_type = :table AND a.entity_id = :id ORDER BY a.at, a.id
                """, new MapSqlParameterSource("table", TABLE).addValue("id", id), (rs, i) -> {
            JsonNode nv = tree(rs.getString("nv"));
            return new TransportPermitView.AuditEntry(String.valueOf(rs.getLong("id")), rs.getTimestamp("at").toInstant(),
                    rs.getString("full_name") == null ? "System" : rs.getString("full_name"), nv.path("action").asText(""),
                    nv.path("reason").asText(null));
        });
    }

    private static TransportRef ref(Row t) {
        return new TransportRef(t.id(), t.permitNo(), t.parentId(), t.status(), t.validTo(), t.volumeM3());
    }

    private JsonNode tree(String json) {
        try {
            return json == null ? objectMapper.createObjectNode() : objectMapper.readTree(json);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static BigDecimal m3(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP);
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
