package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Data of the FR-27 page. Status and reason values are the ones the page shows, for example under-maintenance. */
public final class MachineFloor {

    private MachineFloor() {
    }

    public record Machine(long id, String name, String type, String status, BigDecimal hoursThisMonth) {
    }

    public record Session(long id, long machineId, String operator, String orderNo, Instant startAt, Instant endAt) {
    }

    public record Downtime(long id, long machineId, String reason, boolean planned, Instant startAt, Instant endAt,
            String notes) {
    }

    public record View(List<Machine> machines, List<Session> sessions, List<Downtime> downtime, List<String> operators,
            List<String> orders) {
    }

    public record NewMachine(String name, String type, String status) {
    }

    public record NewSession(long machineId, String operator, String orderNo) {
    }

    public record NewDowntime(long machineId, String reason, boolean planned, Instant startAt, Instant endAt,
            String notes) {
    }
}
