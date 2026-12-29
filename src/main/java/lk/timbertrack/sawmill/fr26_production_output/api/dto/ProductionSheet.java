package lk.timbertrack.sawmill.fr26_production_output.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Data of the FR-26 page: one output sheet for each FR-25 processing order. */
public final class ProductionSheet {

    private ProductionSheet() {
    }

    public record Order(long orderId, String orderNo, LocalDate date, String location, String operator, String status,
            List<String> logCodes, String species, BigDecimal inputVolumeM3, Long machineId) {
    }

    public record Line(String species, String grade, String size, Integer pieces, BigDecimal volumeM3) {
    }

    /** type is SAWDUST, SLABS_EDGINGS, TRIMMINGS or DEFECTS. */
    public record Waste(String type, BigDecimal volumeM3, boolean byProduct) {
    }

    /** action is SAVED or REOPENED; at is an ISO date-time. */
    public record Event(String action, String by, String at, String note) {
    }

    /** status is DRAFT or SAVED (saved means posted to stock). */
    public record View(long orderId, String batchNo, Long machineId, List<Line> lines, List<Waste> wastage,
            String status, List<Event> history) {
    }

    public record Input(Long machineId, List<Line> lines, List<Waste> wastage) {
    }

    public record Reopen(String reason) {
    }
}
