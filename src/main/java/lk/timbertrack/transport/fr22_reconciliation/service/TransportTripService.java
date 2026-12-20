package lk.timbertrack.transport.fr22_reconciliation.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ArrivalRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.CheckpointPassRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.LogScanRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconcileRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationResponse;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.TransportTripView;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.TransportTripView.Checkpoint;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.TransportTripView.Log;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.TransportTripView.Reconciliation;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-22 Arrival and reconciliation as the page uses it (/transport/reconciliation/trips): trips on the road or arrived,
 * clearing a checkpoint, confirming arrival, scanning the logs in, and submitting the reconciliation.
 * <p>
 * Submitting is BR-11: the counts and volumes come from the scanned logs and {@link ReconciliationService} (the
 * reconciliation records) applies the transport tolerance. A trip with a missing log is FLAGGED whatever the volume;
 * a FLAGGED trip becomes DISCREPANCY and stays editable until it is reconciled again or its difference is approved
 * (BR-07, on the records endpoint).
 */
@Service
public class TransportTripService {

    private static final List<String> SHOWN = List.of("IN_TRANSIT", "DELIVERED", "DISCREPANCY");
    private static final Set<String> ARRIVED = Set.of("DELIVERED", "DISCREPANCY");
    private static final Set<String> CLOSED = Set.of("MATCHED", "APPROVED");

    private static final String FROM = """
              FROM transport.trips tr
              LEFT JOIN transport.vehicles v ON v.id = tr.vehicle_id
              LEFT JOIN transport.drivers d ON d.id = tr.driver_id
              LEFT JOIN site.sites s ON s.id = tr.origin_site_id
              LEFT JOIN licence.transport_permits tp ON tp.id = tr.transport_permit_id
              LEFT JOIN LATERAL (SELECT r.* FROM transport.reconciliations r WHERE r.trip_id = tr.id ORDER BY r.id DESC LIMIT 1) rc ON true
              LEFT JOIN auth.users ru ON ru.id = rc.created_by
            """;

    private static final String COLUMNS = """
            SELECT tr.id, tr.trip_no, tr.status, v.reg_no, COALESCE(d.full_name, d.driver_code) AS driver_name, d.phone, tp.permit_no,
                   COALESCE(s.name, s.site_code) AS origin, tr.destination, tr.departed_at,
                   COALESCE(tr.eta_at, tr.departed_at + interval '4 hours') AS eta, tr.arrived_at, tr.odometer_km, tr.arrival_note,
                   tr.sawmill_receiver, tr.on_time, rc.id AS rec_id, rc.status AS rec_status, rc.created_at AS rec_at,
                   COALESCE(rc.submitted_by, ru.full_name) AS rec_by, rc.investigation_category, rc.investigation_note,
                   rc.expected_m3, rc.received_m3, rc.loaded_logs, rc.received_logs, rc.missing_logs
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReconciliationService reconciliations;
    private final SettingsService settings;

    public TransportTripService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReconciliationService reconciliations,
            SettingsService settings) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.reconciliations = reconciliations;
        this.settings = settings;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Trips on the road or arrived, latest departure first. q: trip, vehicle, driver, permit. */
    @Transactional(readOnly = true)
    public PageResponse<TransportTripView> list(PageQuery page) {
        MapSqlParameterSource p = new MapSqlParameterSource("shown", SHOWN);
        String where = " WHERE tr.status IN (:shown)";
        if (page.q() != null && !page.q().isBlank()) {
            where += " AND (tr.trip_no ILIKE :q OR v.reg_no ILIKE :q OR d.full_name ILIKE :q OR tp.permit_no ILIKE :q)";
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        Long total = jdbc.queryForObject("SELECT count(*)" + FROM + where, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Head> heads = jdbc.query(COLUMNS + FROM + where + " ORDER BY tr.departed_at DESC NULLS LAST, tr.id DESC LIMIT :limit OFFSET :offset",
                p, (rs, i) -> head(rs));
        return new PageResponse<>(views(heads), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public TransportTripView get(Long tripId) {
        List<Head> heads = jdbc.query(COLUMNS + FROM + " WHERE tr.id = :id", new MapSqlParameterSource("id", tripId), (rs, i) -> head(rs));
        if (heads.isEmpty()) {
            throw new ApiException(TransportTripErrorCode.TRIP_NOT_FOUND, "Trip " + tripId + " was not found");
        }
        return views(heads).get(0);
    }

    // ---- on the road --------------------------------------------------------------------------------------------

    /** An officer cleared the truck at a checkpoint; the next checkpoint becomes the active one. */
    @Transactional
    public TransportTripView passCheckpoint(Long tripId, Long checkpointId, CheckpointPassRequest in) {
        String status = lockTrip(tripId);
        if (!"IN_TRANSIT".equals(status)) {
            throw new ApiException(TransportTripErrorCode.NOT_IN_TRANSIT, "Trip " + tripId + " is " + status + ", not on the road");
        }
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT id, step_no, status, checkpoint FROM transport.trip_checkpoints WHERE id = :cp AND trip_id = :trip
                """, new MapSqlParameterSource("cp", checkpointId).addValue("trip", tripId));
        if (rows.isEmpty()) {
            throw new ApiException(TransportTripErrorCode.CHECKPOINT_NOT_FOUND, "Checkpoint " + checkpointId + " is not on trip " + tripId);
        }
        if ("PASSED".equals(rows.get(0).get("status"))) {
            throw new ApiException(TransportTripErrorCode.CHECKPOINT_PASSED, "Checkpoint " + rows.get(0).get("checkpoint") + " was already passed");
        }
        MapSqlParameterSource p = new MapSqlParameterSource("cp", checkpointId).addValue("trip", tripId)
                .addValue("officer", in.officerName().trim()).addValue("gps", blankToNull(in.gpsCoords()))
                .addValue("note", blankToNull(in.note())).addValue("me", CurrentUser.idOrNull()).addValue("step", rows.get(0).get("step_no"));
        jdbc.update("""
                UPDATE transport.trip_checkpoints SET status = 'PASSED', recorded_at = now(), officer_name = :officer, gps_coords = :gps,
                       note = :note, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :cp
                """, p);
        activateNext(tripId, p);
        audit.record("CHECKPOINT", "transport.trip_checkpoints", checkpointId, null,
                Map.of("trip", tripId, "checkpoint", String.valueOf(rows.get(0).get("checkpoint")), "officer", in.officerName().trim()));
        return get(tripId);
    }

    /**
     * The truck reached the sawmill: the trip is DELIVERED, the remaining checkpoints are passed, the delivery note is
     * received, and, if nothing was scanned yet, every log is marked received so the clerk only unticks the missing ones.
     */
    @Transactional
    public TransportTripView arrive(Long tripId, ArrivalRequest in) {
        String status = lockTrip(tripId);
        if (!"IN_TRANSIT".equals(status)) {
            throw new ApiException(TransportTripErrorCode.NOT_IN_TRANSIT, "Trip " + tripId + " is " + status + ", not on the road");
        }
        Integer odometer = null;
        if (in.odometerKm() != null && !in.odometerKm().isBlank()) {
            try {
                odometer = Integer.valueOf(in.odometerKm().trim());
            } catch (NumberFormatException e) {
                odometer = -1;
            }
            if (odometer < 0) {
                throw new ApiException(TransportTripErrorCode.INVALID_INPUT, "The odometer reading must be whole kilometres",
                        Map.of("field", "odometerKm"));
            }
        }
        String receiver = in.sawmillReceiver().trim();
        MapSqlParameterSource p = new MapSqlParameterSource("trip", tripId).addValue("receiver", receiver).addValue("odometer", odometer)
                .addValue("note", blankToNull(in.arrivalNote())).addValue("me", CurrentUser.idOrNull());
        jdbc.update("""
                UPDATE transport.trips SET status = 'DELIVERED', arrived_at = GREATEST(now(), COALESCE(departed_at, now())),
                       sawmill_receiver = :receiver, odometer_km = :odometer, arrival_note = :note,
                       on_time = (now() <= COALESCE(eta_at, departed_at + interval '4 hours', now())),
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :trip
                """, p);
        jdbc.update("""
                UPDATE transport.trip_checkpoints SET status = 'PASSED', recorded_at = now(),
                       officer_name = COALESCE(officer_name, :receiver),
                       note = CASE WHEN kind = 'DESTINATION' THEN COALESCE(:note, 'Sawmill arrival confirmed')
                                   ELSE COALESCE(note, 'Cleared before arrival') END,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE trip_id = :trip AND status <> 'PASSED'
                """, p);
        Integer scanned = jdbc.queryForObject("SELECT count(*) FROM transport.trip_logs WHERE trip_id = :trip AND received", p, Integer.class);
        if (scanned == null || scanned == 0) {
            jdbc.update("""
                    UPDATE transport.trip_logs SET received = true, scanned_at = now(), scanned_by = :receiver, updated_at = now(),
                           updated_by = :me, version = version + 1
                     WHERE trip_id = :trip
                    """, p);
        }
        jdbc.update("""
                UPDATE transport.delivery_notes SET received_by = :receiver, received_at = now(), updated_at = now(), updated_by = :me,
                       version = version + 1
                 WHERE trip_id = :trip
                """, p);
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("status", "DELIVERED");
        value.put("receiver", receiver);
        value.put("odometerKm", odometer);
        audit.record("ARRIVE", "transport.trips", tripId, null, value);
        return get(tripId);
    }

    // ---- at the sawmill -----------------------------------------------------------------------------------------

    /** Scan a log in (received) or mark it missing. Blocked once the trip is reconciled within tolerance. */
    @Transactional
    public TransportTripView scanLog(Long tripId, String logNo, LogScanRequest in) {
        requireOpenForReconciliation(tripId);
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT tl.id, tl.received FROM transport.trip_logs tl JOIN felling.logs l ON l.id = tl.log_id
                 WHERE tl.trip_id = :trip AND l.log_no = :log
                """, new MapSqlParameterSource("trip", tripId).addValue("log", logNo == null ? "" : logNo.trim()));
        if (rows.isEmpty()) {
            throw new ApiException(TransportTripErrorCode.LOG_NOT_ON_TRIP, "Log " + logNo + " is not on trip " + tripId);
        }
        boolean was = Boolean.TRUE.equals(rows.get(0).get("received"));
        boolean received = in == null || in.received() == null ? !was : in.received();
        String scanner = in != null && in.scannedBy() != null && !in.scannedBy().isBlank() ? in.scannedBy().trim() : "Yard scanner";
        jdbc.update("""
                UPDATE transport.trip_logs SET received = :received, scanned_at = CASE WHEN :received THEN now() END,
                       scanned_by = CASE WHEN :received THEN :scanner END, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("received", received).addValue("scanner", scanner).addValue("me", CurrentUser.idOrNull())
                .addValue("id", rows.get(0).get("id")));
        return get(tripId);
    }

    /**
     * BR-11: reconcile the arrived trip from its scanned logs. MATCHED keeps it DELIVERED; FLAGGED (outside the transport
     * tolerance, or any log missing) moves it to DISCREPANCY with the investigation category.
     */
    @Transactional
    public TransportTripView reconcile(Long tripId, ReconcileRequest in) {
        Map<String, Object> latest = requireOpenForReconciliation(tripId);
        Map<String, Object> counts = jdbc.queryForMap("""
                SELECT count(*) AS loaded, count(*) FILTER (WHERE received) AS received,
                       COALESCE(sum(volume_m3), 0) AS loaded_m3, COALESCE(sum(volume_m3) FILTER (WHERE received), 0) AS received_m3
                  FROM transport.trip_logs WHERE trip_id = :trip
                """, new MapSqlParameterSource("trip", tripId));
        int loaded = ((Number) counts.get("loaded")).intValue();
        int received = ((Number) counts.get("received")).intValue();
        int missing = loaded - received;
        BigDecimal loadedM3 = m3((BigDecimal) counts.get("loaded_m3"));
        BigDecimal receivedM3 = m3((BigDecimal) counts.get("received_m3"));
        String category = in.investigationCategory();
        String note = blankToNull(in.investigationNote());

        ReconciliationResponse saved;
        if (latest == null) {
            saved = reconciliations.create(new ReconciliationRequest(tripId, loadedM3, receivedM3, null, null, loaded, received, missing,
                    category, note, null, null));
        } else {
            Long id = ((Number) latest.get("id")).longValue();
            Long version = ((Number) latest.get("version")).longValue();
            saved = reconciliations.update(id, new ReconciliationRequest(tripId, loadedM3, receivedM3, null, null, loaded, received, missing,
                    category, note, null, version));
        }
        String outcome = saved.status();
        if (missing > 0 && !"FLAGGED".equals(outcome)) {
            outcome = "FLAGGED";
        }
        if ("FLAGGED".equals(outcome) && category == null) {
            category = missing > 0 ? "MISSING_IN_TRANSIT" : "VOLUME_MISMATCH";
        }
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE transport.reconciliations SET status = :status, investigation_category = :category, submitted_by = :by,
                       updated_at = now(), updated_by = :me
                 WHERE id = :id
                """, new MapSqlParameterSource("status", outcome).addValue("category", category).addValue("by", in.submittedBy().trim())
                .addValue("me", me).addValue("id", saved.id()));
        jdbc.update("""
                UPDATE transport.trips SET status = :status, updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :trip
                """, new MapSqlParameterSource("status", "FLAGGED".equals(outcome) ? "DISCREPANCY" : "DELIVERED").addValue("me", me)
                .addValue("trip", tripId));
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("reconciliation", saved.id());
        value.put("status", outcome);
        value.put("missingLogs", missing);
        value.put("loadedM3", loadedM3);
        value.put("receivedM3", receivedM3);
        audit.record("RECONCILE", "transport.trips", tripId, null, value);
        return get(tripId);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private String lockTrip(Long tripId) {
        return jdbc.query("SELECT status FROM transport.trips WHERE id = :id FOR UPDATE", new MapSqlParameterSource("id", tripId),
                (rs, i) -> rs.getString(1)).stream().findFirst().orElseThrow(() ->
                        new ApiException(TransportTripErrorCode.TRIP_NOT_FOUND, "Trip " + tripId + " was not found"));
    }

    /** The trip has arrived and is not reconciled within tolerance. Returns its latest reconciliation (id, status, version) or null. */
    private Map<String, Object> requireOpenForReconciliation(Long tripId) {
        String status = lockTrip(tripId);
        if (!ARRIVED.contains(status)) {
            throw new ApiException(TransportTripErrorCode.NOT_ARRIVED, "Trip " + tripId + " is " + status + "; confirm its arrival first");
        }
        List<Map<String, Object>> latest = jdbc.queryForList("""
                SELECT id, status, version FROM transport.reconciliations WHERE trip_id = :trip ORDER BY id DESC LIMIT 1
                """, new MapSqlParameterSource("trip", tripId));
        if (latest.isEmpty()) {
            return null;
        }
        if (CLOSED.contains(String.valueOf(latest.get(0).get("status")))) {
            throw new ApiException(TransportTripErrorCode.ALREADY_RECONCILED, "Trip " + tripId + " is already reconciled ("
                    + latest.get(0).get("status") + ")");
        }
        return latest.get(0);
    }

    private void activateNext(Long tripId, MapSqlParameterSource p) {
        jdbc.update("""
                UPDATE transport.trip_checkpoints SET status = 'ACTIVE', updated_at = now(), version = version + 1
                 WHERE id = (SELECT id FROM transport.trip_checkpoints WHERE trip_id = :trip AND status = 'PENDING'
                              ORDER BY step_no NULLS LAST, id LIMIT 1)
                   AND NOT EXISTS (SELECT 1 FROM transport.trip_checkpoints WHERE trip_id = :trip AND status = 'ACTIVE')
                """, p);
    }

    private record Head(Long id, String tripNo, String status, String regNo, String driverName, String phone, String permitNo, String origin,
            String destination, Instant departedAt, Instant etaAt, Instant arrivedAt, Integer odometerKm, String arrivalNote,
            String receiver, Boolean onTime, Long recId, String recStatus, Instant recAt, String recBy, String category, String recNote,
            BigDecimal expectedM3, BigDecimal receivedM3) {
    }

    private List<TransportTripView> views(List<Head> heads) {
        if (heads.isEmpty()) {
            return List.of();
        }
        List<Long> ids = heads.stream().map(Head::id).toList();
        MapSqlParameterSource p = new MapSqlParameterSource("ids", ids);
        Map<Long, List<Checkpoint>> checkpoints = new LinkedHashMap<>();
        jdbc.query("""
                SELECT id, trip_id, step_no, kind, checkpoint, location, status, recorded_at, officer_name, gps_coords, note
                  FROM transport.trip_checkpoints WHERE trip_id IN (:ids) AND step_no IS NOT NULL ORDER BY trip_id, step_no
                """, p, rs -> {
                    boolean passed = "PASSED".equals(rs.getString("status"));
                    checkpoints.computeIfAbsent(rs.getLong("trip_id"), k -> new ArrayList<>()).add(new Checkpoint(String.valueOf(rs.getLong("id")),
                            rs.getInt("step_no"), rs.getString("kind"), text(rs.getString("checkpoint")), text(rs.getString("location")),
                            rs.getString("status"), passed ? instant(rs.getTimestamp("recorded_at")) : null, rs.getString("officer_name"),
                            rs.getString("gps_coords"), rs.getString("note")));
                });
        Map<Long, List<Log>> logs = new LinkedHashMap<>();
        jdbc.query("""
                SELECT tl.trip_id, l.log_no, sp.common_name, COALESCE(tl.volume_m3, l.volume_m3) AS volume_m3, tl.created_at, tl.received,
                       tl.scanned_at, tl.scanned_by
                  FROM transport.trip_logs tl
                  JOIN felling.logs l ON l.id = tl.log_id
                  LEFT JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                  LEFT JOIN admin.species sp ON sp.id = COALESCE(l.species_id, ft.species_id)
                 WHERE tl.trip_id IN (:ids) ORDER BY tl.trip_id, tl.id
                """, p, rs -> {
                    boolean received = rs.getBoolean("received");
                    logs.computeIfAbsent(rs.getLong("trip_id"), k -> new ArrayList<>()).add(new Log(rs.getString("log_no"),
                            text(rs.getString("common_name")), m3(rs.getBigDecimal("volume_m3")), "UNDER_BARK",
                            instant(rs.getTimestamp("created_at")), received, received ? instant(rs.getTimestamp("scanned_at")) : null,
                            received ? rs.getString("scanned_by") : null));
                });
        BigDecimal tolerance = settings.transportTolerancePct();
        List<TransportTripView> out = new ArrayList<>();
        for (Head h : heads) {
            List<Log> tripLogs = logs.getOrDefault(h.id(), List.of());
            Reconciliation rec = null;
            if (h.recId() != null) {
                List<String> missing = tripLogs.stream().filter(l -> !l.received()).map(Log::logId).toList();
                int loaded = tripLogs.size();
                int receivedCount = loaded - missing.size();
                BigDecimal loadedM3 = h.expectedM3() != null ? m3(h.expectedM3())
                        : m3(tripLogs.stream().map(Log::volumeM3).reduce(BigDecimal.ZERO, BigDecimal::add));
                BigDecimal receivedM3 = h.receivedM3() != null ? m3(h.receivedM3()) : BigDecimal.ZERO.setScale(3);
                rec = new Reconciliation(h.recAt(), text(h.recBy()), "FLAGGED".equals(h.recStatus()) || "PENDING".equals(h.recStatus())
                        ? "FLAGGED" : "MATCHED", h.category(), h.recNote(), missing, loaded, receivedCount, loadedM3, receivedM3, missing.size(),
                        loadedM3.subtract(receivedM3));
            }
            Instant now = Instant.now();
            boolean onTime = h.onTime() != null ? h.onTime() : h.etaAt() == null || !now.isAfter(h.etaAt());
            String origin = text(h.origin());
            String destination = text(h.destination());
            out.add(new TransportTripView(String.valueOf(h.id()), h.tripNo(), text(h.regNo()), text(h.driverName()), text(h.phone()),
                    text(h.permitNo()), origin, destination, origin + " → " + destination, h.departedAt(), h.etaAt(), h.arrivedAt(),
                    h.odometerKm(), h.arrivalNote(), h.receiver(), onTime, pageStatus(h.status(), h.recStatus()),
                    checkpoints.getOrDefault(h.id(), List.of()), tripLogs, rec, tolerance));
        }
        return out;
    }

    /** IN_TRANSIT; arrived without a reconciliation = ARRIVED_PENDING; FLAGGED = DISCREPANCY_FLAGGED; MATCHED or APPROVED = RECONCILED_MATCHED. */
    static String pageStatus(String tripStatus, String reconciliationStatus) {
        if ("IN_TRANSIT".equals(tripStatus)) {
            return "IN_TRANSIT";
        }
        if (reconciliationStatus == null || "PENDING".equals(reconciliationStatus)) {
            return "ARRIVED_PENDING";
        }
        return "FLAGGED".equals(reconciliationStatus) ? "DISCREPANCY_FLAGGED" : "RECONCILED_MATCHED";
    }

    private static Head head(ResultSet rs) throws SQLException {
        return new Head(rs.getLong("id"), rs.getString("trip_no"), rs.getString("status"), rs.getString("reg_no"), rs.getString("driver_name"),
                rs.getString("phone"), rs.getString("permit_no"), rs.getString("origin"), rs.getString("destination"),
                instant(rs.getTimestamp("departed_at")), instant(rs.getTimestamp("eta")), instant(rs.getTimestamp("arrived_at")),
                (Integer) rs.getObject("odometer_km"), rs.getString("arrival_note"), rs.getString("sawmill_receiver"),
                (Boolean) rs.getObject("on_time"), (Long) rs.getObject("rec_id"), rs.getString("rec_status"), instant(rs.getTimestamp("rec_at")),
                rs.getString("rec_by"), rs.getString("investigation_category"), rs.getString("investigation_note"),
                rs.getBigDecimal("expected_m3"), rs.getBigDecimal("received_m3"));
    }

    private static BigDecimal m3(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(3) : value.setScale(3, RoundingMode.HALF_UP);
    }

    private static Instant instant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
