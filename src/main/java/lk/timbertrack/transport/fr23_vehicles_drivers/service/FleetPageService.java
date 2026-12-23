package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FleetInput;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FleetState;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-23 as the vehicles and drivers page uses it: one state (vehicles, drivers, fuel and maintenance logs) and changes
 * that answer with the new state. The vehicle-driver link is stored on the vehicle. The *Service classes stay for the
 * plain record endpoints.
 */
@Service
public class FleetPageService {

    private static final int LOG_LIMIT = 500;
    private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;

    public FleetPageService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
    }

    @Transactional(readOnly = true)
    public FleetState state() {
        MapSqlParameterSource p = new MapSqlParameterSource("limit", LOG_LIMIT);
        List<FleetState.Vehicle> vehicles = jdbc.query("""
                SELECT * FROM transport.vehicles WHERE status <> 'RETIRED' ORDER BY updated_at DESC, id DESC
                """, p, (rs, i) -> vehicle(rs));
        List<FleetState.Driver> drivers = jdbc.query("""
                SELECT d.*, v.id AS vehicle_id FROM transport.drivers d
                  LEFT JOIN transport.vehicles v ON v.assigned_driver_id = d.id AND v.status <> 'RETIRED'
                 WHERE d.status <> 'INACTIVE' ORDER BY d.updated_at DESC, d.id DESC
                """, p, (rs, i) -> driver(rs));
        List<FleetState.Fuel> fuel = jdbc.query("""
                SELECT * FROM transport.fuel_logs ORDER BY filled_on DESC NULLS LAST, id DESC LIMIT :limit
                """, p, (rs, i) -> fuel(rs));
        List<FleetState.Maintenance> maintenance = jdbc.query("""
                SELECT * FROM transport.maintenance_logs ORDER BY service_date DESC NULLS LAST, id DESC LIMIT :limit
                """, p, (rs, i) -> maintenance(rs));
        return new FleetState(vehicles, drivers, fuel, maintenance);
    }

    @Transactional
    public FleetState saveVehicle(Long id, FleetInput.Vehicle in) {
        String regNo = in.regNo().trim().toUpperCase(Locale.ROOT);
        requireUnique("transport.vehicles", "reg_no", regNo, id, FleetErrorCode.DUPLICATE_REG_NO, "Vehicle " + regNo + " already exists");
        Long driverId = optionalId(in.assignedDriverId());
        if (driverId != null) {
            requireDriver(driverId);
        }
        Matcher m = NUMBER.matcher(in.capacityLabel() == null ? "" : in.capacityLabel());
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("regNo", regNo).addValue("type", in.vehicleType())
                .addValue("label", blankToNull(in.capacityLabel())).addValue("tons", m.find() ? new BigDecimal(m.group()) : null)
                .addValue("revenue", in.revenueLicenceExpiry()).addValue("insurance", in.insuranceExpiry())
                .addValue("odo", km(in.currentOdometerKm())).addValue("due", km(in.nextServiceDueKm()))
                .addValue("status", in.status()).addValue("depot", blankToNull(in.depotLocation()))
                .addValue("user", CurrentUser.idOrNull());
        if (id == null) {
            id = insert("""
                    INSERT INTO transport.vehicles (reg_no, type, capacity_label, capacity_tons, revenue_lic_expires,
                           insurance_expires, current_odometer_km, last_service_odometer_km, next_service_due_km, status,
                           depot_location, created_by, updated_by)
                    VALUES (:regNo, :type, :label, :tons, :revenue, :insurance, COALESCE(:odo, 0), COALESCE(:odo, 0), :due,
                            :status, :depot, :user, :user)
                    """, p);
            audit.record("CREATE", "transport.vehicles", id, null, in);
        } else {
            requireVehicle(id);
            jdbc.update("""
                    UPDATE transport.vehicles SET reg_no = :regNo, type = :type,
                           capacity_label = COALESCE(:label, capacity_label), capacity_tons = COALESCE(:tons, capacity_tons),
                           revenue_lic_expires = :revenue, insurance_expires = :insurance,
                           current_odometer_km = COALESCE(:odo, current_odometer_km),
                           next_service_due_km = COALESCE(:due, next_service_due_km), status = :status,
                           depot_location = COALESCE(:depot, depot_location), version = version + 1, updated_at = now(),
                           updated_by = :user
                     WHERE id = :id
                    """, p.addValue("id", id));
            audit.record("UPDATE", "transport.vehicles", id, null, in);
        }
        assign(id, driverId);
        return state();
    }

    @Transactional
    public FleetState saveDriver(Long id, FleetInput.Driver in) {
        String licenceNo = in.licenceNo().trim().toUpperCase(Locale.ROOT);
        requireUnique("transport.drivers", "licence_no", licenceNo, id, FleetErrorCode.DUPLICATE_LICENCE_NO,
                "Licence " + licenceNo + " is already registered");
        Long vehicleId = optionalId(in.assignedVehicleId());
        if (vehicleId != null) {
            requireVehicle(vehicleId);
        }
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("name", in.fullName().trim()).addValue("nic", blankToNull(in.nicOrEmployeeId()))
                .addValue("licenceNo", licenceNo).addValue("class", in.licenceClass()).addValue("expires", in.licenceExpiry())
                .addValue("phone", blankToNull(in.contactPhone())).addValue("status", in.dutyStatus())
                .addValue("user", CurrentUser.idOrNull());
        if (id == null) {
            p.addValue("code", references.next("DRV"));
            id = insert("""
                    INSERT INTO transport.drivers (driver_code, full_name, nic_or_employee_id, licence_no, licence_class,
                           licence_expires, phone, status, created_by, updated_by)
                    VALUES (:code, :name, :nic, :licenceNo, :class, :expires, :phone, :status, :user, :user)
                    """, p);
            audit.record("CREATE", "transport.drivers", id, null, in);
        } else {
            requireDriver(id);
            jdbc.update("""
                    UPDATE transport.drivers SET full_name = :name, nic_or_employee_id = COALESCE(:nic, nic_or_employee_id),
                           licence_no = :licenceNo, licence_class = :class, licence_expires = :expires,
                           phone = COALESCE(:phone, phone), status = :status, version = version + 1, updated_at = now(),
                           updated_by = :user
                     WHERE id = :id
                    """, p.addValue("id", id));
            audit.record("UPDATE", "transport.drivers", id, null, in);
        }
        MapSqlParameterSource link = new MapSqlParameterSource("driver", id);
        jdbc.update("UPDATE transport.vehicles SET assigned_driver_id = NULL, updated_at = now() WHERE assigned_driver_id = :driver", link);
        if (vehicleId != null) {
            jdbc.update("UPDATE transport.vehicles SET assigned_driver_id = :driver, updated_at = now() WHERE id = :vehicle",
                    link.addValue("vehicle", vehicleId));
        }
        return state();
    }

    @Transactional
    public FleetState logFuel(FleetInput.Fuel in) {
        Long vehicleId = optionalId(in.vehicleId());
        Current vehicle = requireVehicle(vehicleId);
        positive(in.liters(), "liters");
        positive(in.totalCostLkr(), "totalCostLkr");
        notFuture(in.date());
        int odo = in.odometerKm() == null ? vehicle.odometer() : km(in.odometerKm());
        if (odo < vehicle.odometer()) {
            throw invalid("odometerKm", "The odometer cannot be lower than the last reading (" + vehicle.odometer() + " km)");
        }
        Long id = insert("""
                INSERT INTO transport.fuel_logs (vehicle_id, driver_id, trip_ref, filled_on, litres, cost_lkr, odometer_km,
                       previous_odometer_km, station_notes, created_by, updated_by)
                VALUES (:vehicle, :driver, :tripRef, :date, :litres, :cost, :odo, :previous, :notes, :user, :user)
                """, new MapSqlParameterSource("vehicle", vehicleId).addValue("driver", vehicle.driverId())
                .addValue("tripRef", blankToNull(in.tripRef())).addValue("date", in.date()).addValue("litres", in.liters())
                .addValue("cost", in.totalCostLkr()).addValue("odo", odo).addValue("previous", vehicle.odometer())
                .addValue("notes", blankToNull(in.stationNotes())).addValue("user", CurrentUser.idOrNull()));
        jdbc.update("UPDATE transport.vehicles SET current_odometer_km = :odo, updated_at = now() WHERE id = :id",
                new MapSqlParameterSource("odo", odo).addValue("id", vehicleId));
        audit.record("CREATE", "transport.fuel_logs", id, null, in);
        return state();
    }

    @Transactional
    public FleetState logMaintenance(FleetInput.Maintenance in) {
        Long vehicleId = optionalId(in.vehicleId());
        Current vehicle = requireVehicle(vehicleId);
        positive(in.costLkr(), "costLkr");
        notFuture(in.date());
        int odo = in.odometerKm() == null ? vehicle.odometer() : km(in.odometerKm());
        int due = in.nextServiceDueKm() == null ? odo + 10_000 : km(in.nextServiceDueKm());
        if (due <= odo) {
            throw invalid("nextServiceDueKm", "The next service must be above the odometer reading");
        }
        String invoice = blankToNull(in.workshopInvoiceNo());
        Long id = insert("""
                INSERT INTO transport.maintenance_logs (vehicle_id, driver_id, service_date, type, description, cost_lkr,
                       odometer_km, next_service_due_km, workshop_invoice_no, created_by, updated_by)
                VALUES (:vehicle, :driver, :date, :type, :description, :cost, :odo, :due, :invoice, :user, :user)
                """, new MapSqlParameterSource("vehicle", vehicleId).addValue("driver", vehicle.driverId())
                .addValue("date", in.date()).addValue("type", in.serviceType()).addValue("description", blankToNull(in.description()))
                .addValue("cost", in.costLkr()).addValue("odo", odo).addValue("due", due).addValue("invoice", invoice)
                .addValue("user", CurrentUser.idOrNull()));
        jdbc.update("""
                UPDATE transport.vehicles SET current_odometer_km = GREATEST(COALESCE(current_odometer_km, 0), :odo),
                       last_service_odometer_km = :odo, next_service_due_km = :due,
                       status = CASE WHEN :active THEN 'ACTIVE' ELSE status END, updated_at = now()
                 WHERE id = :id
                """, new MapSqlParameterSource("odo", odo).addValue("due", due).addValue("active", in.markVehicleActive())
                .addValue("id", vehicleId));
        audit.record("CREATE", "transport.maintenance_logs", id, null, in);
        return state();
    }

    /** One year from today. A vehicle gets a new revenue licence, and its insurance is extended if it ends sooner. */
    @Transactional
    public FleetState renew(FleetInput.Renew in) {
        Long id = optionalId(in.targetId());
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("next", CompanyClock.today().plusDays(365))
                .addValue("user", CurrentUser.idOrNull());
        if ("VEHICLE".equals(in.kind())) {
            requireVehicle(id);
            jdbc.update("""
                    UPDATE transport.vehicles SET revenue_lic_expires = :next,
                           insurance_expires = GREATEST(COALESCE(insurance_expires, :next), :next), version = version + 1,
                           updated_at = now(), updated_by = :user
                     WHERE id = :id
                    """, p);
            audit.record("RENEW", "transport.vehicles", id, null, in);
        } else {
            requireDriver(id);
            jdbc.update("""
                    UPDATE transport.drivers SET licence_expires = :next, version = version + 1, updated_at = now(),
                           updated_by = :user
                     WHERE id = :id
                    """, p);
            audit.record("RENEW", "transport.drivers", id, null, in);
        }
        return state();
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private record Current(int odometer, Long driverId) {
    }

    private void assign(Long vehicleId, Long driverId) {
        MapSqlParameterSource p = new MapSqlParameterSource("vehicle", vehicleId).addValue("driver", driverId);
        if (driverId != null) {
            jdbc.update("UPDATE transport.vehicles SET assigned_driver_id = NULL, updated_at = now() WHERE assigned_driver_id = :driver AND id <> :vehicle", p);
            jdbc.update("UPDATE transport.drivers SET status = 'ON_DUTY', updated_at = now() WHERE id = :driver", p);
        }
        jdbc.update("UPDATE transport.vehicles SET assigned_driver_id = :driver WHERE id = :vehicle", p);
    }

    private Current requireVehicle(Long id) {
        return jdbc.query("""
                SELECT current_odometer_km, assigned_driver_id FROM transport.vehicles
                 WHERE id = :id AND status <> 'RETIRED' FOR UPDATE
                """, new MapSqlParameterSource("id", id),
                (rs, i) -> new Current(rs.getInt("current_odometer_km"), (Long) rs.getObject("assigned_driver_id")))
                .stream().findFirst()
                .orElseThrow(() -> new ApiException(FleetErrorCode.VEHICLE_NOT_FOUND, "Vehicle not found"));
    }

    private void requireDriver(Long id) {
        Integer found = jdbc.queryForObject("SELECT count(*) FROM transport.drivers WHERE id = :id AND status <> 'INACTIVE'",
                new MapSqlParameterSource("id", id), Integer.class);
        if (found == null || found == 0) {
            throw new ApiException(FleetErrorCode.DRIVER_NOT_FOUND, "Driver not found");
        }
    }

    private void requireUnique(String table, String column, String value, Long id, FleetErrorCode code, String message) {
        Integer found = jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE upper(" + column + ") = :value AND id <> :id",
                new MapSqlParameterSource("value", value).addValue("id", id == null ? -1L : id), Integer.class);
        if (found != null && found > 0) {
            throw new ApiException(code, message, Map.of());
        }
    }

    private Long insert(String sql, MapSqlParameterSource p) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update(sql, p, key, new String[] {"id"});
        return key.getKeyAs(Long.class);
    }

    private static Long optionalId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw invalid("id", "Unknown id " + value);
        }
    }

    private static Integer km(BigDecimal value) {
        if (value == null) {
            return null;
        }
        if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(9_999_999)) > 0) {
            throw invalid("odometerKm", "Enter a distance between 0 and 9999999 km");
        }
        return value.setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private static void positive(BigDecimal value, String field) {
        if (value.signum() <= 0) {
            throw invalid(field, "Must be greater than 0");
        }
    }

    private static void notFuture(LocalDate date) {
        if (date.isAfter(CompanyClock.today())) {
            throw invalid("date", "The date cannot be in the future");
        }
    }

    private static ApiException invalid(String field, String message) {
        return new ApiException(FleetErrorCode.INVALID_INPUT, message, Map.of("field", field));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String text(Object o) {
        return o == null ? null : o.toString();
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String date(ResultSet rs, String column) throws SQLException {
        LocalDate d = rs.getObject(column, LocalDate.class);
        return d == null ? "" : d.toString();
    }

    private static String instant(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? "" : t.toInstant().toString();
    }

    private static FleetState.Vehicle vehicle(ResultSet rs) throws SQLException {
        int odo = rs.getInt("current_odometer_km");
        int due = rs.getInt("next_service_due_km");
        if (rs.wasNull()) {
            due = odo + 10_000;
        }
        BigDecimal tons = rs.getBigDecimal("capacity_tons");
        return new FleetState.Vehicle(rs.getString("id"), rs.getString("reg_no"),
                rs.getString("type") == null ? "HEAVY_TIMBER_LORRY" : rs.getString("type"),
                orEmpty(rs.getString("capacity_label")), tons == null ? BigDecimal.ZERO : tons,
                text(rs.getObject("assigned_driver_id")), date(rs, "revenue_lic_expires"), date(rs, "insurance_expires"), odo,
                rs.getInt("last_service_odometer_km"), due, rs.getString("status"), orEmpty(rs.getString("depot_location")),
                instant(rs, "updated_at"));
    }

    private static FleetState.Driver driver(ResultSet rs) throws SQLException {
        return new FleetState.Driver(rs.getString("id"), rs.getString("driver_code"), orEmpty(rs.getString("full_name")),
                orEmpty(rs.getString("nic_or_employee_id")), rs.getString("licence_no"),
                rs.getString("licence_class") == null ? "HEAVY_C" : rs.getString("licence_class"), date(rs, "licence_expires"),
                text(rs.getObject("vehicle_id")), orEmpty(rs.getString("phone")), rs.getString("status"), instant(rs, "updated_at"));
    }

    private static FleetState.Fuel fuel(ResultSet rs) throws SQLException {
        BigDecimal litres = rs.getBigDecimal("litres") == null ? BigDecimal.ZERO : rs.getBigDecimal("litres");
        BigDecimal cost = rs.getBigDecimal("cost_lkr") == null ? BigDecimal.ZERO : rs.getBigDecimal("cost_lkr");
        int odo = rs.getInt("odometer_km");
        int previous = rs.getInt("previous_odometer_km");
        if (rs.wasNull()) {
            previous = odo;
        }
        boolean any = litres.signum() > 0;
        return new FleetState.Fuel(rs.getString("id"), rs.getString("vehicle_id"), text(rs.getObject("driver_id")),
                rs.getString("trip_ref"), date(rs, "filled_on"), instant(rs, "created_at"), odo, previous, litres, cost,
                any ? cost.divide(litres, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO,
                any ? BigDecimal.valueOf(Math.max(0, odo - previous)).divide(litres, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO,
                orEmpty(rs.getString("station_notes")), "VERIFIED");
    }

    private static FleetState.Maintenance maintenance(ResultSet rs) throws SQLException {
        BigDecimal cost = rs.getBigDecimal("cost_lkr");
        return new FleetState.Maintenance(rs.getString("id"), rs.getString("vehicle_id"), text(rs.getObject("driver_id")),
                rs.getString("type") == null ? "SCHEDULED_SERVICE" : rs.getString("type"), date(rs, "service_date"),
                instant(rs, "created_at"), rs.getInt("odometer_km"), rs.getInt("next_service_due_km"),
                orEmpty(rs.getString("workshop_invoice_no")), orEmpty(rs.getString("description")),
                cost == null ? BigDecimal.ZERO : cost, "VERIFIED");
    }
}
