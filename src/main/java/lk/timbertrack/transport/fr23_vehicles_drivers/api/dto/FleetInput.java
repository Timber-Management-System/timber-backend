package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Request bodies of the vehicles and drivers page. Number fields arrive as strings and may be empty. */
public final class FleetInput {

    private FleetInput() {
    }

    public record Vehicle(
            @NotBlank @Size(max = 64) String regNo,
            @NotBlank @Pattern(regexp = "HEAVY_TIMBER_LORRY|FLATBED_TRUCK|TRACTOR_TRAILER|CRANE_LOADER_TRUCK") String vehicleType,
            @Size(max = 64) String capacityLabel,
            String assignedDriverId,
            @NotNull LocalDate revenueLicenceExpiry,
            @NotNull LocalDate insuranceExpiry,
            BigDecimal currentOdometerKm,
            BigDecimal nextServiceDueKm,
            @NotBlank @Pattern(regexp = "ACTIVE|IN_WORKSHOP|STANDBY") String status,
            @Size(max = 255) String depotLocation) {
    }

    public record Driver(
            @NotBlank @Size(max = 255) String fullName,
            @Size(max = 255) String nicOrEmployeeId,
            @NotBlank @Size(max = 64) String licenceNo,
            @NotBlank @Pattern(regexp = "HEAVY_CE|HEAVY_C|LIGHT_B") String licenceClass,
            @NotNull LocalDate licenceExpiry,
            String assignedVehicleId,
            @Size(max = 32) String contactPhone,
            @NotBlank @Pattern(regexp = "ON_DUTY|STANDBY|ON_LEAVE") String dutyStatus) {
    }

    public record Fuel(
            @NotBlank String vehicleId,
            @Size(max = 64) String tripRef,
            @NotNull LocalDate date,
            BigDecimal odometerKm,
            @NotNull BigDecimal liters,
            @NotNull BigDecimal totalCostLkr,
            @Size(max = 500) String stationNotes) {
    }

    public record Maintenance(
            @NotBlank String vehicleId,
            @NotBlank @Pattern(regexp = "SCHEDULED_SERVICE|BRAKE_SUSPENSION|TYRE_REPLACEMENT|TRANSMISSION_OIL|CRANE_HYDRAULIC|EMERGENCY_REPAIR") String serviceType,
            @NotNull LocalDate date,
            BigDecimal odometerKm,
            BigDecimal nextServiceDueKm,
            @Size(max = 128) String workshopInvoiceNo,
            @Size(max = 4000) String description,
            @NotNull BigDecimal costLkr,
            boolean markVehicleActive) {
    }

    public record Renew(@NotBlank @Pattern(regexp = "VEHICLE|DRIVER") String kind, @NotBlank String targetId) {
    }
}
