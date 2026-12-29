package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import java.math.BigDecimal;
import java.util.List;

/** Everything the vehicles and drivers page shows. Every change answers with the new state. */
public record FleetState(List<Vehicle> vehicles, List<Driver> drivers, List<Fuel> fuelLogs, List<Maintenance> maintenanceLogs) {

    public record Vehicle(String id, String regNo, String vehicleType, String capacityLabel, BigDecimal capacityTons,
            String assignedDriverId, String revenueLicenceExpiry, String insuranceExpiry, int currentOdometerKm,
            int lastServiceOdometerKm, int nextServiceDueKm, String status, String depotLocation, String updatedAt) {
    }

    public record Driver(String id, String driverCode, String fullName, String nicOrEmployeeId, String licenceNo,
            String licenceClass, String licenceExpiry, String assignedVehicleId, String contactPhone, String dutyStatus,
            String updatedAt) {
    }

    public record Fuel(String id, String vehicleId, String driverId, String tripRef, String date, String recordedAt,
            int odometerKm, int previousOdometerKm, BigDecimal liters, BigDecimal totalCostLkr, BigDecimal unitPriceLkr,
            BigDecimal efficiencyKmPerL, String stationNotes, String status) {
    }

    public record Maintenance(String id, String vehicleId, String driverId, String serviceType, String date,
            String recordedAt, int odometerKm, int nextServiceDueKm, String workshopInvoiceNo, String description,
            BigDecimal costLkr, String status) {
    }
}
