package lk.timbertrack.transport.fr20_trips.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr08_transport_permit.service.TransportPermitService;
import lk.timbertrack.transport.fr20_trips.api.dto.TripFormOptionsView;
import lk.timbertrack.transport.fr20_trips.api.dto.TripInput;
import lk.timbertrack.transport.fr20_trips.api.dto.TripView;
import lk.timbertrack.transport.fr20_trips.api.dto.TripView.TripLogView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-20 Trips as the trips and create trip pages use them (GET /transport/trips, GET .../form-options, POST, and
 * POST .../{id}/depart for a saved trip).
 * <p>
 * Saving a trip reserves its logs (a log is on one open trip at a time) and leaves it PLANNED. Dispatching it is one
 * transaction: the four checks of the wireframe (BR-04 transport permit, driver licence, vehicle service, the logs'
 * felling permits) all pass, the logs are on the permit (BR-03), the permit counts the trip (FR-08), the trip and its
 * logs go IN_TRANSIT, its delivery note (FR-21) is numbered and its route checkpoints (FR-22) are laid out. A failed
 * check saves nothing and answers 409 DISPATCH_CHECKS_FAILED with details.failed listing the checks.
 * {@link TripService} stays for the other modules (FR-22, FR-24).
 */
@Service
public class TripPageService {

    public static final String TABLE = "transport.trips";
    /** Planned time on the road until the trip is due at its destination. */
    static final Duration ETA = Duration.ofHours(4);
    private static final List<String> OPEN = List.of("PLANNED", "IN_TRANSIT");
    private static final List<String> OPEN_PERMITS = List.of("PENDING", "ACTIVE", "IN_TRANSIT");
    private static final Map<String, String> SORTS = Map.of("id", "tr.id", "tripCode", "tr.trip_no", "departedAt", "departed",
            "status", "tr.status", "volumeM3", "tr.loaded_m3", "createdAt", "tr.created_at");

    private static final String FROM = """
              FROM transport.trips tr
              LEFT JOIN transport.vehicles v ON v.id = tr.vehicle_id
              LEFT JOIN transport.drivers d ON d.id = tr.driver_id
              LEFT JOIN site.sites s ON s.id = tr.origin_site_id
              LEFT JOIN licence.transport_permits tp ON tp.id = tr.transport_permit_id
              LEFT JOIN LATERAL (SELECT dn.note_no FROM transport.delivery_notes dn WHERE dn.trip_id = tr.id ORDER BY dn.id LIMIT 1) n ON true
            """;

    private static final String COLUMNS = """
            SELECT tr.id, tr.trip_no, tr.vehicle_id, v.reg_no, tr.driver_id, COALESCE(d.full_name, d.driver_code) AS driver_name,
                   COALESCE(s.name, s.site_code) AS origin, tr.destination, tp.permit_no, tr.loaded_m3,
                   COALESCE(tr.departed_at, tr.planned_departure) AS departed, tr.arrived_at, tr.status, n.note_no,
                   tr.created_at, tr.updated_at
            """;

    /** A trip log with its tree, species and felling permit. :today decides whether the felling permit is still valid. */
    private static final String LOG_COLUMNS = """
            SELECT l.id, l.log_no, l.status, t.tag_no, fp.permit_no AS felling_permit,
                   (fp.status = 'ACTIVE' AND (fp.expires_on IS NULL OR fp.expires_on >= :today)) AS felling_valid,
                   sp.common_name AS species, l.length_m, l.volume_m3
              FROM felling.logs l
              JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
              LEFT JOIN site.trees t ON t.id = ft.tree_id
              LEFT JOIN licence.felling_permits fp ON fp.id = ft.permit_id
              LEFT JOIN admin.species sp ON sp.id = COALESCE(l.species_id, ft.species_id)
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final TransportPermitService transportPermits;

    public TripPageService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references,
            TransportPermitService transportPermits) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.transportPermits = transportPermits;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /**
     * Newest departure first. Filters: q (trip, vehicle, driver, permit, delivery note), status, origin (site name).
     * Cancelled trips are left out unless status=CANCELLED is asked for.
     */
    @Transactional(readOnly = true)
    public PageResponse<TripView> list(PageQuery page, Map<String, String> params) {
        List<String> where = new ArrayList<>();
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (has(page.q())) {
            where.add("(tr.trip_no ILIKE :q OR v.reg_no ILIKE :q OR d.full_name ILIKE :q OR tp.permit_no ILIKE :q OR n.note_no ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (has(params.get("status")) && !"ALL".equalsIgnoreCase(params.get("status").trim())) {
            where.add("tr.status = :status");
            p.addValue("status", params.get("status").trim().toUpperCase(Locale.ROOT));
        } else {
            where.add("tr.status <> 'CANCELLED'");
        }
        if (has(params.get("origin")) && !"ALL".equalsIgnoreCase(params.get("origin").trim())) {
            where.add("(s.name = :origin OR s.site_code = :origin)");
            p.addValue("origin", params.get("origin").trim());
        }
        String condition = " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*)" + FROM + condition, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(COLUMNS + FROM + condition + " ORDER BY " + orderBy(page.sort()) + " LIMIT :limit OFFSET :offset",
                p, (rs, i) -> row(rs));
        return new PageResponse<>(views(rows), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public TripView get(Long id) {
        List<Row> rows = jdbc.query(COLUMNS + FROM + " WHERE tr.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> row(rs));
        if (rows.isEmpty()) {
            throw new ApiException(TripErrorCode.TRIP_NOT_FOUND, "Trip " + id + " was not found");
        }
        return views(rows).get(0);
    }

    /** The create trip page's drop-downs, the logs free to load and a preview of the next numbers. */
    @Transactional(readOnly = true)
    public TripFormOptionsView formOptions() {
        LocalDate today = CompanyClock.today();
        MapSqlParameterSource p = new MapSqlParameterSource("today", today).addValue("open", OPEN);
        List<TripFormOptionsView.Vehicle> vehicles = jdbc.query("""
                SELECT v.id, v.reg_no, COALESCE(v.capacity_tons, v.capacity_m3) AS capacity, %s AS service_ok
                  FROM transport.vehicles v WHERE v.status <> 'RETIRED' ORDER BY v.reg_no
                """.formatted(SERVICE_OK), p, (rs, i) -> new TripFormOptionsView.Vehicle(String.valueOf(rs.getLong("id")),
                rs.getString("reg_no"), rs.getBigDecimal("capacity"), rs.getBoolean("service_ok")));
        List<TripFormOptionsView.Driver> drivers = jdbc.query("""
                SELECT d.id, COALESCE(d.full_name, d.driver_code) AS name, d.licence_expires
                  FROM transport.drivers d WHERE d.status NOT IN ('INACTIVE', 'ON_LEAVE') ORDER BY name
                """, p, (rs, i) -> {
                    LocalDate expires = rs.getObject("licence_expires", LocalDate.class);
                    return new TripFormOptionsView.Driver(String.valueOf(rs.getLong("id")), rs.getString("name"),
                            expires == null ? "" : expires.toString());
                });
        List<String> origins = jdbc.queryForList("""
                SELECT DISTINCT COALESCE(s.name, s.site_code) AS name FROM site.sites s ORDER BY name
                """, p, String.class);
        List<String> destinations = jdbc.queryForList("""
                SELECT DISTINCT COALESCE(l.name, l.code) AS name FROM inventory.locations l
                 WHERE l.active AND l.type IN ('YARD', 'MILL') ORDER BY name
                """, p, String.class);
        List<TripLogView> logs = jdbc.query(LOG_COLUMNS + """
                 WHERE l.status = 'ACTIVE'
                   AND NOT EXISTS (SELECT 1 FROM transport.trip_logs tl JOIN transport.trips tr ON tr.id = tl.trip_id
                                    WHERE tl.log_id = l.id AND tr.status IN (:open))
                 ORDER BY fp.permit_no NULLS LAST, l.log_no
                """, p, (rs, i) -> logView(rs));
        return new TripFormOptionsView(vehicles, drivers, origins, destinations, logs, preview("TRP"), preview("DN"));
    }

    // ---- recording ----------------------------------------------------------------------------------------------

    /** Save (PLANNED, the logs reserved) or, with dispatch, send the trip on its way. */
    @Transactional
    public TripView create(TripInput in) {
        Long vehicleId = number(in.vehicleId());
        Long driverId = number(in.driverId());
        Vehicle vehicle = vehicleId == null ? null : vehicle(vehicleId);
        Driver driver = driverId == null ? null : driver(driverId);
        if (vehicle == null || driver == null) {
            throw new ApiException(TripErrorCode.VEHICLE_OR_DRIVER_NOT_FOUND, vehicle == null ? "Vehicle not found" : "Driver not found",
                    Map.of("field", vehicle == null ? "vehicleId" : "driverId"));
        }
        Instant departure = departure(in.departure());
        Long originId = site(in.originSite());
        String destination = in.destinationMill().trim();
        if (destination.equalsIgnoreCase(in.originSite().trim())) {
            throw new ApiException(TripErrorCode.INVALID_INPUT, "The destination must differ from the origin", Map.of("field", "destinationMill"));
        }
        Long permitId = null;
        if (has(in.permitRef())) {
            permitId = transportPermits.byNumber(in.permitRef()).map(TransportPermitService.TransportRef::id).orElseThrow(() ->
                    new ApiException(TripErrorCode.PERMIT_NOT_FOUND, "Transport permit " + in.permitRef().trim() + " was not found",
                            Map.of("field", "permitRef")));
        }
        List<LoadLog> logs = lockFreeLogs(in.logIds(), null);
        BigDecimal loaded = total(logs);

        Long me = CurrentUser.idOrNull();
        String tripNo = references.next("TRP");
        Long id = jdbc.queryForObject("""
                INSERT INTO transport.trips (trip_no, transport_permit_id, vehicle_id, driver_id, origin_site_id, destination,
                                             planned_departure, loaded_m3, status, created_by, updated_by)
                VALUES (:no, :permit, :vehicle, :driver, :origin, :destination, :departure, :loaded, 'PLANNED', :me, :me)
                RETURNING id
                """, new MapSqlParameterSource("no", tripNo).addValue("permit", permitId).addValue("vehicle", vehicleId)
                .addValue("driver", driverId).addValue("origin", originId).addValue("destination", destination)
                .addValue("departure", OffsetDateTime.ofInstant(departure, CompanyClock.ZONE)).addValue("loaded", loaded).addValue("me", me),
                Long.class);
        for (LoadLog log : logs) {
            jdbc.update("""
                    INSERT INTO transport.trip_logs (trip_id, log_id, volume_m3, created_by, updated_by) VALUES (:trip, :log, :volume, :me, :me)
                    """, new MapSqlParameterSource("trip", id).addValue("log", log.id()).addValue("volume", log.volume()).addValue("me", me));
        }
        Map<String, Object> created = new LinkedHashMap<>();
        created.put("tripNo", tripNo);
        created.put("status", "PLANNED");
        created.put("logs", logs.stream().map(LoadLog::logNo).toList());
        audit.record("CREATE", TABLE, id, null, created);
        if (in.dispatch()) {
            dispatch(id);
        }
        return get(id);
    }

    /** Dispatch a saved (PLANNED) trip: the same checks and steps as dispatching from the create page. */
    @Transactional
    public TripView depart(Long id) {
        String status = jdbc.query("SELECT status FROM transport.trips WHERE id = :id FOR UPDATE", new MapSqlParameterSource("id", id),
                (rs, i) -> rs.getString(1)).stream().findFirst().orElseThrow(() ->
                        new ApiException(TripErrorCode.TRIP_NOT_FOUND, "Trip " + id + " was not found"));
        if (!"PLANNED".equals(status)) {
            throw new ApiException(TripErrorCode.DISPATCH_CHECKS_FAILED, "Only a planned trip can be dispatched; this one is " + status,
                    Map.of("failed", List.of("status"), "status", status));
        }
        dispatch(id);
        return get(id);
    }

    // ---- dispatch -----------------------------------------------------------------------------------------------

    private void dispatch(Long id) {
        Planned trip = jdbc.queryForObject("""
                SELECT tr.trip_no, tr.transport_permit_id, tr.vehicle_id, tr.driver_id, tr.planned_departure, tr.destination,
                       COALESCE(s.name, s.site_code) AS origin
                  FROM transport.trips tr LEFT JOIN site.sites s ON s.id = tr.origin_site_id WHERE tr.id = :id
                """, new MapSqlParameterSource("id", id), (rs, i) -> new Planned(rs.getString("trip_no"),
                (Long) rs.getObject("transport_permit_id"), rs.getLong("vehicle_id"), rs.getLong("driver_id"),
                instant(rs.getTimestamp("planned_departure")), rs.getString("destination"), rs.getString("origin")));
        Instant departure = trip.departure() == null ? Instant.now() : trip.departure();
        LocalDate today = CompanyClock.today();
        LocalDate day = departure.atZone(CompanyClock.ZONE).toLocalDate();
        LocalDate lastDay = day.isAfter(today) ? day : today;
        List<LoadLog> logs = tripLogs(id, day);
        BigDecimal loaded = total(logs);

        Set<String> failed = new LinkedHashSet<>();
        List<String> reasons = new ArrayList<>();
        Permit permit = trip.permitId() == null ? null : permit(trip.permitId());
        if (permit == null) {
            failed.add("permit");
            reasons.add("a transport permit is needed to dispatch");
        } else {
            checkPermit(permit, day, lastDay, loaded, logs.size(), failed, reasons);
        }
        Driver driver = driver(trip.driverId());
        if (driver.licenceExpires() == null || driver.licenceExpires().isBefore(lastDay)) {
            failed.add("licence");
            reasons.add("the driver's licence " + (driver.licenceExpires() == null ? "expiry is not recorded" : "expired on " + driver.licenceExpires()));
        }
        Vehicle vehicle = vehicle(trip.vehicleId());
        if (!vehicle.serviceOk()) {
            failed.add("service");
            reasons.add("vehicle " + vehicle.regNo() + " is not road-worthy (status, insurance, revenue licence or service overdue)");
        }
        if (logs.isEmpty()) {
            failed.add("logs");
            reasons.add("no logs are loaded");
        }
        for (LoadLog log : logs) {
            if (!log.fellingValid()) {
                failed.add("logs");
                reasons.add(log.logNo() + " was cut under felling permit " + (log.fellingPermit() == null ? "-" : log.fellingPermit())
                        + ", which is no longer valid");
            }
        }
        if (permit != null && !failed.contains("permit")) {
            checkPermitLogs(permit, logs, failed, reasons);
        }
        if (!failed.isEmpty()) {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("failed", List.copyOf(failed));
            details.put("reasons", reasons);
            throw new ApiException(TripErrorCode.DISPATCH_CHECKS_FAILED, "Dispatch checks failed: " + String.join("; ", reasons), details);
        }

        Long me = CurrentUser.idOrNull();
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("me", me).addValue("permit", permit.id())
                .addValue("departed", OffsetDateTime.ofInstant(departure, CompanyClock.ZONE))
                .addValue("eta", OffsetDateTime.ofInstant(departure.plus(ETA), CompanyClock.ZONE)).addValue("loaded", loaded);
        jdbc.update("""
                INSERT INTO licence.transport_permit_logs (transport_permit_id, log_id, volume_m3, created_by, updated_by)
                SELECT :permit, tl.log_id, tl.volume_m3, :me, :me FROM transport.trip_logs tl WHERE tl.trip_id = :id
                ON CONFLICT (transport_permit_id, log_id) DO NOTHING
                """, p);
        transportPermits.dispatch(permit.id());
        jdbc.update("""
                UPDATE transport.trips SET status = 'IN_TRANSIT', departed_at = :departed, eta_at = :eta, dispatched_by = :me,
                       loaded_m3 = :loaded, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, p);
        jdbc.update("""
                UPDATE felling.logs SET status = 'IN_TRANSIT', updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id IN (SELECT log_id FROM transport.trip_logs WHERE trip_id = :id)
                """, p);
        String noteNo = references.next("DN");
        jdbc.update("""
                INSERT INTO transport.delivery_notes (note_no, trip_id, created_by, updated_by) VALUES (:note, :id, :me, :me)
                """, new MapSqlParameterSource("note", noteNo).addValue("id", id).addValue("me", me));
        addCheckpoints(id, trip.origin(), trip.destination(), departure, me);
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("status", "IN_TRANSIT");
        value.put("transportPermit", permit.permitNo());
        value.put("deliveryNote", noteNo);
        value.put("loadedM3", loaded);
        value.put("logs", logs.size());
        audit.record("DISPATCH", TABLE, id, null, value);
    }

    /** BR-04 on the transport permit, the way FR-08 dispatches it (per trip: once while ACTIVE; per consignment: trips left). */
    private static void checkPermit(Permit t, LocalDate day, LocalDate lastDay, BigDecimal loaded, int logCount, Set<String> failed,
            List<String> reasons) {
        boolean perTrip = "PER_TRIP".equals(t.scope());
        boolean dispatchable = perTrip ? "ACTIVE".equals(t.status())
                : ("ACTIVE".equals(t.status()) || "IN_TRANSIT".equals(t.status())) && t.completedTrips() < t.scheduledTrips();
        if (!dispatchable) {
            failed.add("permit");
            reasons.add("transport permit " + t.permitNo() + " is " + t.status()
                    + ("IN_TRANSIT".equals(t.status()) ? " with no trip left to dispatch" : ""));
            return;
        }
        if ((t.validFrom() != null && day.isBefore(t.validFrom())) || t.validTo() == null || t.validTo().isBefore(lastDay)) {
            failed.add("permit");
            reasons.add("transport permit " + t.permitNo() + " is not valid on " + day + " (valid " + t.validFrom() + " to " + t.validTo() + ")");
        }
        if (t.maxM3() != null && loaded.compareTo(t.maxM3()) > 0) {
            failed.add("permit");
            reasons.add("the load of " + loaded.toPlainString() + " m³ is over the permit limit of " + t.maxM3().toPlainString() + " m³");
        }
        if (t.maxLogs() != null && logCount > t.maxLogs()) {
            failed.add("permit");
            reasons.add(logCount + " logs is over the permit limit of " + t.maxLogs());
        }
    }

    /** BR-03: a permit that lists its logs covers only those; a log listed on another open permit cannot go. */
    private void checkPermitLogs(Permit permit, List<LoadLog> logs, Set<String> failed, List<String> reasons) {
        if (logs.isEmpty()) {
            return;
        }
        List<Long> ids = logs.stream().map(LoadLog::id).toList();
        Set<Long> listed = Set.copyOf(jdbc.queryForList("SELECT log_id FROM licence.transport_permit_logs WHERE transport_permit_id = :id",
                new MapSqlParameterSource("id", permit.id()), Long.class));
        List<String> elsewhere = jdbc.queryForList("""
                SELECT DISTINCT l.log_no FROM licence.transport_permit_logs tl
                  JOIN licence.transport_permits t ON t.id = tl.transport_permit_id
                  JOIN felling.logs l ON l.id = tl.log_id
                 WHERE tl.log_id IN (:ids) AND t.id <> :permit AND t.status IN (:open)
                """, new MapSqlParameterSource("ids", ids).addValue("permit", permit.id()).addValue("open", OPEN_PERMITS), String.class);
        for (String logNo : elsewhere) {
            failed.add("logs");
            reasons.add(logNo + " is listed on another open transport permit");
        }
        if (!listed.isEmpty()) {
            for (LoadLog log : logs) {
                if (!listed.contains(log.id())) {
                    failed.add("logs");
                    reasons.add(log.logNo() + " is not listed on transport permit " + permit.permitNo());
                }
            }
        }
    }

    /** ORIGIN (passed on departure), two road checkpoints (the first is next) and the DESTINATION. */
    private void addCheckpoints(Long tripId, String origin, String destination, Instant departure, Long me) {
        String[][] steps = {
            {"ORIGIN", nonBlank(origin, "Origin"), "Felling site", "PASSED"},
            {"CHECKPOINT_1", "Forest Department checkpoint", "Range office barrier", "ACTIVE"},
            {"CHECKPOINT_2", "Police checkpoint", "Highway barrier", "PENDING"},
            {"DESTINATION", nonBlank(destination, "Destination"), "Receiving gate", "PENDING"},
        };
        for (int i = 0; i < steps.length; i++) {
            boolean passed = "PASSED".equals(steps[i][3]);
            jdbc.update("""
                    INSERT INTO transport.trip_checkpoints (trip_id, step_no, kind, checkpoint, location, status, recorded_at, created_by, updated_by)
                    VALUES (:trip, :step, :kind, :name, :location, :status, :at, :me, :me)
                    """, new MapSqlParameterSource("trip", tripId).addValue("step", i + 1).addValue("kind", steps[i][0])
                    .addValue("name", steps[i][1]).addValue("location", steps[i][2]).addValue("status", steps[i][3])
                    .addValue("at", passed ? OffsetDateTime.ofInstant(departure, CompanyClock.ZONE) : null).addValue("me", me));
        }
    }

    // ---- loading ------------------------------------------------------------------------------------------------

    private record Row(Long id, String tripNo, Long vehicleId, String regNo, Long driverId, String driverName, String origin,
            String destination, String permitNo, BigDecimal loaded, Instant departed, Instant arrived, String status, String noteNo,
            Instant createdAt, Instant updatedAt) {
    }

    private record LoadLog(Long id, String logNo, String status, String treeTag, String fellingPermit, boolean fellingValid, String species,
            BigDecimal length, BigDecimal volume) {
    }

    private record Vehicle(Long id, String regNo, boolean serviceOk) {
    }

    private record Driver(Long id, String name, LocalDate licenceExpires) {
    }

    private record Permit(Long id, String permitNo, String status, String scope, LocalDate validFrom, LocalDate validTo, BigDecimal maxM3,
            Integer maxLogs, int completedTrips, int scheduledTrips) {
    }

    private record Planned(String tripNo, Long permitId, Long vehicleId, Long driverId, Instant departure, String destination, String origin) {
    }

    /** ACTIVE, insurance and revenue licence in date (when recorded) and the latest service not overdue. */
    private static final String SERVICE_OK = """
            (v.status = 'ACTIVE' AND (v.insurance_expires IS NULL OR v.insurance_expires >= :today)
             AND (v.revenue_lic_expires IS NULL OR v.revenue_lic_expires >= :today)
             AND COALESCE((SELECT m.next_due_on FROM transport.maintenance_logs m WHERE m.vehicle_id = v.id
                            ORDER BY m.service_date DESC NULLS LAST, m.id DESC LIMIT 1), :today) >= :today)""";

    private Vehicle vehicle(Long id) {
        return jdbc.query("SELECT v.id, v.reg_no, " + SERVICE_OK + " AS service_ok FROM transport.vehicles v WHERE v.id = :id",
                new MapSqlParameterSource("id", id).addValue("today", CompanyClock.today()),
                (rs, i) -> new Vehicle(rs.getLong("id"), rs.getString("reg_no"), rs.getBoolean("service_ok"))).stream().findFirst().orElse(null);
    }

    private Driver driver(Long id) {
        return jdbc.query("SELECT d.id, COALESCE(d.full_name, d.driver_code) AS name, d.licence_expires FROM transport.drivers d WHERE d.id = :id",
                new MapSqlParameterSource("id", id), (rs, i) -> new Driver(rs.getLong("id"), rs.getString("name"),
                        rs.getObject("licence_expires", LocalDate.class))).stream().findFirst().orElse(null);
    }

    private Permit permit(Long id) {
        return jdbc.query("""
                SELECT id, permit_no, status, scope, valid_from, valid_to, max_m3, max_logs, completed_trips, scheduled_trips
                  FROM licence.transport_permits WHERE id = :id FOR UPDATE
                """, new MapSqlParameterSource("id", id), (rs, i) -> new Permit(rs.getLong("id"), rs.getString("permit_no"),
                rs.getString("status"), rs.getString("scope"), rs.getObject("valid_from", LocalDate.class), rs.getObject("valid_to", LocalDate.class),
                rs.getBigDecimal("max_m3"), (Integer) rs.getObject("max_logs"), rs.getInt("completed_trips"), rs.getInt("scheduled_trips")))
                .stream().findFirst().orElse(null);
    }

    private Long site(String name) {
        return jdbc.query("""
                SELECT id FROM site.sites WHERE lower(name) = lower(:name) OR lower(site_code) = lower(:name) ORDER BY id LIMIT 1
                """, new MapSqlParameterSource("name", name.trim()), (rs, i) -> rs.getLong(1)).stream().findFirst().orElseThrow(() ->
                new ApiException(TripErrorCode.UNKNOWN_SITE, "Origin site " + name.trim() + " was not found", Map.of("field", "originSite")));
    }

    /**
     * Locks the logs and checks each is tagged (ACTIVE) and not on another open trip. {@code tripId} = the trip they may
     * already be on. 409 LOG_UNAVAILABLE lists the ones that cannot go.
     */
    private List<LoadLog> lockFreeLogs(List<String> logNos, Long tripId) {
        List<String> wanted = logNos.stream().filter(TripPageService::has).map(String::trim).distinct().toList();
        if (wanted.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource p = new MapSqlParameterSource("nos", wanted).addValue("today", CompanyClock.today());
        jdbc.query("SELECT id FROM felling.logs WHERE log_no IN (:nos) ORDER BY id FOR UPDATE", p, (rs, i) -> rs.getLong(1));
        Map<String, LoadLog> found = new LinkedHashMap<>();
        jdbc.query(LOG_COLUMNS + " WHERE l.log_no IN (:nos)", p, (rs, i) -> found.put(rs.getString("log_no"), loadLog(rs)));
        Set<String> onTrips = Set.copyOf(jdbc.queryForList("""
                SELECT l.log_no FROM transport.trip_logs tl JOIN transport.trips tr ON tr.id = tl.trip_id JOIN felling.logs l ON l.id = tl.log_id
                 WHERE l.log_no IN (:nos) AND tr.status IN (:open) AND (CAST(:trip AS bigint) IS NULL OR tr.id <> :trip)
                """, p.addValue("open", OPEN).addValue("trip", tripId), String.class));
        List<String> unavailable = new ArrayList<>();
        List<LoadLog> logs = new ArrayList<>();
        for (String no : wanted) {
            LoadLog log = found.get(no);
            if (log == null || !"ACTIVE".equals(log.status()) || onTrips.contains(no)) {
                unavailable.add(no);
            } else {
                logs.add(log);
            }
        }
        if (!unavailable.isEmpty()) {
            throw new ApiException(TripErrorCode.LOG_UNAVAILABLE, "These logs cannot be loaded (unknown, not tagged, moved on or on another trip): "
                    + String.join(", ", unavailable), Map.of("field", "logIds", "logIds", unavailable));
        }
        return logs;
    }

    private List<LoadLog> tripLogs(Long tripId, LocalDate day) {
        return jdbc.query(LOG_COLUMNS + " JOIN transport.trip_logs tl ON tl.log_id = l.id WHERE tl.trip_id = :trip ORDER BY tl.id",
                new MapSqlParameterSource("trip", tripId).addValue("today", day), (rs, i) -> loadLog(rs));
    }

    private List<TripView> views(List<Row> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Long> ids = rows.stream().map(Row::id).toList();
        Map<Long, List<TripLogView>> logs = new LinkedHashMap<>();
        Map<Long, Integer> received = new LinkedHashMap<>();
        jdbc.query("""
                SELECT tl.trip_id, tl.received, l.log_no, t.tag_no, fp.permit_no AS felling_permit,
                       (fp.status = 'ACTIVE' AND (fp.expires_on IS NULL OR fp.expires_on >= :today)) AS felling_valid,
                       sp.common_name AS species, l.length_m, COALESCE(tl.volume_m3, l.volume_m3) AS volume_m3
                  FROM transport.trip_logs tl
                  JOIN felling.logs l ON l.id = tl.log_id
                  JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                  LEFT JOIN site.trees t ON t.id = ft.tree_id
                  LEFT JOIN licence.felling_permits fp ON fp.id = ft.permit_id
                  LEFT JOIN admin.species sp ON sp.id = COALESCE(l.species_id, ft.species_id)
                 WHERE tl.trip_id IN (:ids) ORDER BY tl.trip_id, tl.id
                """, new MapSqlParameterSource("ids", ids).addValue("today", CompanyClock.today()), rs -> {
                    long trip = rs.getLong("trip_id");
                    logs.computeIfAbsent(trip, k -> new ArrayList<>()).add(logView(rs));
                    if (rs.getBoolean("received")) {
                        received.merge(trip, 1, Integer::sum);
                    }
                });
        List<TripView> out = new ArrayList<>();
        for (Row r : rows) {
            List<TripLogView> list = logs.getOrDefault(r.id(), List.of());
            BigDecimal volume = r.loaded() != null ? r.loaded()
                    : list.stream().map(TripLogView::volumeM3).filter(v -> v != null).reduce(BigDecimal.ZERO, BigDecimal::add);
            Integer receivedCount = r.arrived() == null ? null : received.getOrDefault(r.id(), 0);
            out.add(new TripView(String.valueOf(r.id()), r.tripNo(), r.vehicleId() == null ? "" : String.valueOf(r.vehicleId()),
                    nonBlank(r.regNo(), ""), r.driverId() == null ? "" : String.valueOf(r.driverId()), nonBlank(r.driverName(), ""),
                    nonBlank(r.origin(), ""), nonBlank(r.destination(), ""), nonBlank(r.permitNo(), ""), list, receivedCount,
                    volume.setScale(3, RoundingMode.HALF_UP), r.departed(), r.status(), r.noteNo(), r.createdAt(), r.updatedAt()));
        }
        return out;
    }

    private static Row row(ResultSet rs) throws SQLException {
        return new Row(rs.getLong("id"), rs.getString("trip_no"), (Long) rs.getObject("vehicle_id"), rs.getString("reg_no"),
                (Long) rs.getObject("driver_id"), rs.getString("driver_name"), rs.getString("origin"), rs.getString("destination"),
                rs.getString("permit_no"), rs.getBigDecimal("loaded_m3"), instant(rs.getTimestamp("departed")), instant(rs.getTimestamp("arrived_at")),
                rs.getString("status"), rs.getString("note_no"), instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("updated_at")));
    }

    private static LoadLog loadLog(ResultSet rs) throws SQLException {
        return new LoadLog(rs.getLong("id"), rs.getString("log_no"), rs.getString("status"), rs.getString("tag_no"),
                rs.getString("felling_permit"), rs.getBoolean("felling_valid"), rs.getString("species"), rs.getBigDecimal("length_m"),
                rs.getBigDecimal("volume_m3"));
    }

    private static TripLogView logView(ResultSet rs) throws SQLException {
        BigDecimal volume = rs.getBigDecimal("volume_m3");
        return new TripLogView(rs.getString("log_no"), nonBlank(rs.getString("tag_no"), ""), nonBlank(rs.getString("felling_permit"), ""),
                rs.getBoolean("felling_valid"), nonBlank(rs.getString("species"), ""), rs.getBigDecimal("length_m"),
                volume == null ? BigDecimal.ZERO.setScale(3) : volume.setScale(3, RoundingMode.HALF_UP));
    }

    /** The next number {@link ReferenceGenerator} would give, without taking it. */
    private String preview(String prefix) {
        int year = CompanyClock.today().getYear();
        Long last = jdbc.query("SELECT last_value FROM admin.reference_counters WHERE prefix = :prefix AND year = :year",
                new MapSqlParameterSource("prefix", prefix).addValue("year", year), (rs, i) -> rs.getLong(1)).stream().findFirst().orElse(0L);
        return String.format("%s-%d-%06d", prefix, year, last + 1);
    }

    private static BigDecimal total(List<LoadLog> logs) {
        return logs.stream().map(LoadLog::volume).filter(v -> v != null).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(3, RoundingMode.HALF_UP);
    }

    /** A datetime-local value (company time zone) or a full ISO instant. */
    static Instant departure(String value) {
        String v = value.trim();
        try {
            return LocalDateTime.parse(v).atZone(CompanyClock.ZONE).toInstant();
        } catch (DateTimeParseException e) {
            try {
                return OffsetDateTime.parse(v).toInstant();
            } catch (DateTimeParseException e2) {
                throw new ApiException(TripErrorCode.INVALID_INPUT, "departure must be a date and time such as 2026-12-10T07:00",
                        Map.of("field", "departure"));
            }
        }
    }

    private String orderBy(String sort) {
        if (!has(sort)) {
            return "departed DESC NULLS LAST, tr.id DESC";
        }
        String[] parts = sort.split(",");
        String column = SORTS.get(parts[0].trim());
        if (column == null) {
            return "departed DESC NULLS LAST, tr.id DESC";
        }
        boolean desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        return column + (desc ? " DESC NULLS LAST" : " ASC NULLS LAST") + ", tr.id DESC";
    }

    private static Long number(String value) {
        try {
            return value == null ? null : Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Instant instant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static boolean has(String value) {
        return value != null && !value.isBlank();
    }
}
