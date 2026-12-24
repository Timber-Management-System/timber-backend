package lk.timbertrack.sawmill.fr28_quality_grading.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Data of the FR-28 page: inspections with their timber, evidence and trace, and the choices of the wizard. */
public final class InspectionDesk {

    private InspectionDesk() {
    }

    public record Timber(String timberBatchId, String species, String timberType, String dimensions, Integer quantity,
            BigDecimal volume, String storageLocation) {
    }

    public record Evidence(long fileId, String name, long size, String mimeType) {
    }

    public record Movement(String id, String description, Instant occurredAt, String user) {
    }

    public record Trace(String treeId, String permitId, String logId) {
    }

    public record Stock(BigDecimal processed, BigDecimal reserved, BigDecimal isolated) {
    }

    /** status DRAFT, PENDING, PASSED or REJECTED; grade A, B, C, REJECTED or NOT_GRADED. */
    public record Record(String inspectionNo, String status, String grade, LocalDate inspectionDate, String inspector,
            String orderNo, String batchNo, Timber timber, JsonNode assessment, JsonNode defect, List<Evidence> evidence,
            Trace trace, Stock stock, List<Movement> movements, Instant updatedAt) {
    }

    public record Batch(String batchNo, String orderNo, Timber timber) {
    }

    public record View(List<Record> records, List<Batch> batches, List<String> inspectors, List<String> species,
            List<String> locations, String currentInspector, LocalDate today) {
    }

    /** intent is DRAFT, PASSED or REJECTED. inspectionNo is null for a new inspection. */
    public record Save(String inspectionNo, String intent, LocalDate inspectionDate, String inspector, String batchNo,
            Timber timber, String grade, JsonNode assessment, JsonNode defect, BigDecimal isolatedM3,
            List<Long> evidenceFileIds) {
    }
}
