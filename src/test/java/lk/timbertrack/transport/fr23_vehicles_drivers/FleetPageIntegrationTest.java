package lk.timbertrack.transport.fr23_vehicles_drivers;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.transport.TransportTestBase;
import org.junit.jupiter.api.Test;

/** FR-23 as the page uses it: add a driver and a vehicle, assign, record fuel and service, renew. */
class FleetPageIntegrationTest extends TransportTestBase {

    private static final String BASE = "/api/v1/transport/vehicles-drivers";

    @Test
    void theFleetPageCanBeFilledAndRead() throws Exception {
        String today = CompanyClock.today().toString();
        JsonNode state = body(call(postJson(BASE + "/drivers", Map.of("fullName", "Fleet " + tag, "nicOrEmployeeId", "EMP-1",
                "licenceNo", "FL-" + tag, "licenceClass", "HEAVY_CE", "licenceExpiry", today, "assignedVehicleId", "",
                "contactPhone", "0771234567", "dutyStatus", "STANDBY"))).andExpect(status().isOk()));
        String driverId = idOf(state.get("drivers"), "licenceNo", "FL-" + tag);

        Map<String, Object> vehicle = Map.of("regNo", "fl " + tag, "vehicleType", "FLATBED_TRUCK", "capacityLabel", "12 Tons",
                "assignedDriverId", driverId, "revenueLicenceExpiry", today, "insuranceExpiry", today,
                "currentOdometerKm", "1000", "nextServiceDueKm", "6000", "status", "ACTIVE");
        state = body(call(postJson(BASE + "/vehicles", vehicle)).andExpect(status().isOk()));
        String vehicleId = idOf(state.get("vehicles"), "regNo", "FL " + tag.toUpperCase());

        call(postJson(BASE + "/vehicles", vehicle)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_REG_NO"));
        call(getJson(BASE)).andExpect(status().isOk())
                .andExpect(jsonPath("$.drivers[?(@.id == '" + driverId + "')].assignedVehicleId").value(vehicleId))
                .andExpect(jsonPath("$.drivers[?(@.id == '" + driverId + "')].dutyStatus").value("ON_DUTY"));

        call(postJson(BASE + "/fuel-logs", Map.of("vehicleId", vehicleId, "tripRef", "", "date", today, "odometerKm", "1100",
                "liters", "20", "totalCostLkr", "7000", "stationNotes", ""))).andExpect(status().isOk())
                .andExpect(jsonPath("$.fuelLogs[?(@.vehicleId == '" + vehicleId + "')].efficiencyKmPerL").value(5.0))
                .andExpect(jsonPath("$.vehicles[?(@.id == '" + vehicleId + "')].currentOdometerKm").value(1100));

        call(postJson(BASE + "/maintenance-logs", Map.of("vehicleId", vehicleId, "serviceType", "TYRE_REPLACEMENT", "date", today,
                "odometerKm", "1100", "nextServiceDueKm", "", "workshopInvoiceNo", "W1", "description", "Tyres",
                "costLkr", "5000", "markVehicleActive", true))).andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicles[?(@.id == '" + vehicleId + "')].nextServiceDueKm").value(11100));

        call(postJson(BASE + "/renew", Map.of("kind", "DRIVER", "targetId", driverId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.drivers[?(@.id == '" + driverId + "')].licenceExpiry")
                        .value(CompanyClock.today().plusDays(365).toString()));
    }

    private static String idOf(JsonNode items, String field, String value) {
        for (JsonNode item : items) {
            if (value.equals(item.get(field).asText())) {
                return item.get("id").asText();
            }
        }
        throw new AssertionError("No item with " + field + " = " + value);
    }
}
