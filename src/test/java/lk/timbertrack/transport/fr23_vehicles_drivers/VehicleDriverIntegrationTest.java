package lk.timbertrack.transport.fr23_vehicles_drivers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class VehicleDriverIntegrationTest extends ApiTestBase {

    private static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static Map<String, Object> vehicle(String regNo) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("regNo", regNo);
        body.put("type", "TRUCK");
        body.put("capacityM3", 12.500);
        body.put("ownership", "COMPANY");
        body.put("insuranceExpires", LocalDate.now().plusYears(1).toString());
        body.put("revenueLicExpires", LocalDate.now().plusYears(1).toString());
        return body;
    }

    private static Map<String, Object> driver(String code, String licence) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("driverCode", code);
        body.put("fullName", "Driver " + suffix());
        body.put("licenceNo", licence);
        body.put("licenceExpires", LocalDate.now().plusYears(1).toString());
        body.put("phone", "+94 77 123 4567");
        return body;
    }

    @Test
    void vehicleHappyPathDuplicateValidationVersionAndPaging() throws Exception {
        signInAs("TRANSPORT_OFFICER");
        String regNo = "WP FR23 " + suffix();

        JsonNode created = body(call(postJson("/api/v1/transport/vehicles-drivers/vehicles", vehicle(regNo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.regNo").value(regNo))
                .andExpect(jsonPath("$.status").value("ACTIVE")));
        String id = created.get("id").asText();

        call(postJson("/api/v1/transport/vehicles-drivers/vehicles", vehicle(regNo.toLowerCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_REG_NO"));

        call(postJson("/api/v1/transport/vehicles-drivers/vehicles", Map.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        call(getJson("/api/v1/transport/vehicles-drivers/vehicles/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.regNo").value(regNo));
        call(getJson("/api/v1/transport/vehicles-drivers/vehicles/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        Map<String, Object> update = vehicle(regNo);
        update.put("version", created.get("version").asLong());
        update.put("type", "LORRY");
        JsonNode updated = body(call(putJson("/api/v1/transport/vehicles-drivers/vehicles/{id}", update, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("LORRY")));

        call(putJson("/api/v1/transport/vehicles-drivers/vehicles/{id}", update, id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        call(getJson("/api/v1/transport/vehicles-drivers/vehicles?q={q}&status=ACTIVE&sort=regNo,asc&page=1&pageSize=10", regNo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].regNo").value(regNo));

        jdbc.update("UPDATE transport.vehicles SET status = 'RETIRED' WHERE id = ?", Long.valueOf(id));
        Map<String, Object> retiredUpdate = vehicle(regNo);
        retiredUpdate.put("version", updated.get("version").asLong());
        call(putJson("/api/v1/transport/vehicles-drivers/vehicles/{id}", retiredUpdate, id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
    }

    @Test
    void driverHappyPathDuplicatesReferencesAndStatusConflicts() throws Exception {
        signInAs("TRANSPORT_OFFICER");
        String code = "DRV-F23-" + suffix();
        String licence = "DL-F23-" + suffix();

        JsonNode created = body(call(postJson("/api/v1/transport/vehicles-drivers/drivers", driver(code, licence)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.driverCode").value(code))
                .andExpect(jsonPath("$.status").value("STANDBY")));

        call(postJson("/api/v1/transport/vehicles-drivers/drivers", driver(code.toLowerCase(), "DL-OTHER-" + suffix())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_DRIVER_CODE"));
        call(postJson("/api/v1/transport/vehicles-drivers/drivers", driver("DRV-OTHER-" + suffix(), licence)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_LICENCE_NO"));

        Map<String, Object> unknownUser = driver("DRV-NEW-" + suffix(), "DL-NEW-" + suffix());
        unknownUser.put("userId", 999999999L);
        call(postJson("/api/v1/transport/vehicles-drivers/drivers", unknownUser))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        Map<String, Object> expired = driver("DRV-EXP-" + suffix(), "DL-EXP-" + suffix());
        expired.put("licenceExpires", LocalDate.now().minusDays(1).toString());
        call(postJson("/api/v1/transport/vehicles-drivers/drivers", expired))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        String id = created.get("id").asText();
        Map<String, Object> update = driver(code, licence);
        update.put("version", created.get("version").asLong());
        update.put("fullName", "Updated Driver");
        JsonNode updated = body(call(putJson("/api/v1/transport/vehicles-drivers/drivers/{id}", update, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Driver")));

        call(putJson("/api/v1/transport/vehicles-drivers/drivers/{id}", update, id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        call(getJson("/api/v1/transport/vehicles-drivers/drivers?q={q}&status=STANDBY&sort=fullName,asc&page=1&pageSize=5", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].driverCode").value(code));

        jdbc.update("UPDATE transport.drivers SET status = 'INACTIVE' WHERE id = ?", Long.valueOf(id));
        update.put("version", updated.get("version").asLong());
        call(putJson("/api/v1/transport/vehicles-drivers/drivers/{id}", update, id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
    }

    @Test
    void fuelAndMaintenanceLogsValidateReferencesAndDates() throws Exception {
        signInAs("TRANSPORT_OFFICER");

        String vehicleReg = "WP LOG " + suffix();
        JsonNode vehicle = body(call(postJson("/api/v1/transport/vehicles-drivers/vehicles", vehicle(vehicleReg)))
                .andExpect(status().isCreated()));
        long vehicleId = vehicle.get("id").asLong();

        Map<String, Object> fuel = new LinkedHashMap<>();
        fuel.put("vehicleId", vehicleId);
        fuel.put("filledOn", LocalDate.now().toString());
        fuel.put("litres", 45.50);
        fuel.put("costLkr", 12500.00);
        fuel.put("odometerKm", 12000);
        JsonNode fuelCreated = body(call(postJson("/api/v1/transport/vehicles-drivers/fuel-logs", fuel))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicleId").value(vehicleId)));

        Map<String, Object> fuelUpdate = new LinkedHashMap<>(fuel);
        fuelUpdate.put("litres", 46.50);
        fuelUpdate.put("version", fuelCreated.get("version").asLong());
        call(putJson("/api/v1/transport/vehicles-drivers/fuel-logs/{id}", fuelUpdate, fuelCreated.get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.litres").value(46.5));

        fuel.put("vehicleId", 999999999L);
        call(postJson("/api/v1/transport/vehicles-drivers/fuel-logs", fuel))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        fuel.put("vehicleId", vehicleId);
        fuel.put("tripId", 999999999L);
        call(postJson("/api/v1/transport/vehicles-drivers/fuel-logs", fuel))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        Map<String, Object> maintenance = new LinkedHashMap<>();
        maintenance.put("vehicleId", vehicleId);
        maintenance.put("serviceDate", LocalDate.now().minusDays(10).toString());
        maintenance.put("type", "OIL_CHANGE");
        maintenance.put("description", "Routine service");
        maintenance.put("costLkr", 18000.00);
        maintenance.put("odometerKm", 11950);
        maintenance.put("nextDueOn", LocalDate.now().plusMonths(3).toString());
        JsonNode maintenanceCreated = body(call(postJson("/api/v1/transport/vehicles-drivers/maintenance-logs", maintenance))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("OIL_CHANGE")));

        maintenance.put("nextDueOn", LocalDate.now().minusDays(20).toString());
        maintenance.put("version", maintenanceCreated.get("version").asLong());
        call(putJson("/api/v1/transport/vehicles-drivers/maintenance-logs/{id}", maintenance, maintenanceCreated.get("id").asText()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        call(getJson("/api/v1/transport/vehicles-drivers/fuel-logs?vehicleId={id}&sort=filledOn,desc&page=1&pageSize=10", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1));
        call(getJson("/api/v1/transport/vehicles-drivers/maintenance-logs?q=service&sort=serviceDate,desc&page=1&pageSize=10"))
                .andExpect(status().isOk());
        call(getJson("/api/v1/transport/vehicles-drivers/fuel-logs/999999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rolePermissionIsEnforced() throws Exception {
        signInAs("SALES");
        call(getJson("/api/v1/transport/vehicles-drivers/vehicles")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        call(postJson("/api/v1/transport/vehicles-drivers/vehicles", vehicle("WP FORBIDDEN " + suffix())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
