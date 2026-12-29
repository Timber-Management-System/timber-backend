package lk.timbertrack.inventory.fr33_traceability.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Response for GET /api/v1/inventory/traceability/search.
 * Returns the full chain of custody for timber traced by log number, QR code, batch number, or invoice number.
 */
public record TraceabilitySearchResponse(
        String query,
        int matchCount,
        List<CustodyChain> results) {

    public record CustodyChain(
            boolean br03Compliant,
            PermitNode permit,
            TreeNode tree,
            FelledTreeNode felledTree,
            LogNode log,
            TripNode trip,
            ReceiptNode receipt,
            ProcessingOrderNode processingOrder,
            OutputBatchNode outputBatch,
            StockItemNode stockItem,
            DispatchNode dispatch,
            InvoiceNode invoice) {
    }

    public record PermitNode(
            Long id,
            String permitNo,
            String status,
            LocalDate validFrom,
            LocalDate validUntil,
            String issuingOfficer) {
    }

    public record TreeNode(
            Long id,
            String treeNo,
            Long lotId,
            String lotNo,
            Long siteId,
            String siteCode,
            String siteName,
            String speciesName,
            String scientificName,
            BigDecimal girthCm,
            BigDecimal heightM,
            BigDecimal latitude,
            BigDecimal longitude,
            LocalDate surveyedOn,
            String photoUrl) {
    }

    public record FelledTreeNode(
            Long id,
            Long workOrderId,
            String workOrderNo,
            LocalDate felledOn,
            BigDecimal totalVolumeM3,
            String status) {
    }

    public record LogNode(
            Long id,
            String logNo,
            String qrCode,
            String grade,
            BigDecimal lengthM,
            BigDecimal volumeM3,
            String status) {
    }

    public record TripNode(
            Long id,
            String tripNo,
            String vehicleRegNo,
            String driverName,
            Instant departedAt,
            Instant arrivedAt,
            String status,
            String transportPermitNo) {
    }

    public record ReceiptNode(
            Long id,
            String receiptNo,
            Long yardLocationId,
            String yardLocationName,
            Instant receivedAt,
            BigDecimal totalM3,
            String status) {
    }

    public record ProcessingOrderNode(
            Long id,
            String orderNo,
            LocalDate plannedDate,
            BigDecimal targetOutputM3,
            String status) {
    }

    public record OutputBatchNode(
            Long id,
            String outputNo,
            String batchNo,
            LocalDate producedOn,
            BigDecimal totalM3,
            String status) {
    }

    public record StockItemNode(
            Long id,
            String itemCode,
            String batchNo,
            String grade,
            BigDecimal onHandM3,
            String status) {
    }

    public record DispatchNode(
            Long id,
            String dispatchNo,
            Long salesOrderId,
            String salesOrderNo,
            LocalDate dispatchDate,
            String status) {
    }

    public record InvoiceNode(
            Long id,
            String invoiceNo,
            LocalDate issueDate,
            BigDecimal total,
            String status) {
    }
}

