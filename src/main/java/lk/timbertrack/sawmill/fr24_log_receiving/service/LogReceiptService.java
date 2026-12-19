package lk.timbertrack.sawmill.fr24_log_receiving.service;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService;
import lk.timbertrack.businessrules.br03_log_traceability.LogTraceabilityRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.NotImplementedYetException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeResponse;
import lk.timbertrack.felling.fr16_felled_trees.service.FelledTreeService;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogResponse;
import lk.timbertrack.felling.fr17_log_tags.service.TimberLogService;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationResponse;
import lk.timbertrack.inventory.fr30_stock_by_location.service.LocationService;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceipt;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceiptLine;
import lk.timbertrack.sawmill.fr24_log_receiving.repository.LogReceiptLineRepository;
import lk.timbertrack.sawmill.fr24_log_receiving.repository.LogReceiptRepository;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripResponse;
import lk.timbertrack.transport.fr20_trips.service.TripService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-24: validates arriving logs and manages open yard receipts. */
@Service
public class LogReceiptService extends CrudService<LogReceipt, LogReceiptRequest, LogReceiptResponse> {

    private static final Set<String> FILTERS = Set.of(
            "receiptNo", "tripId", "yardLocationId", "receivedBy", "totalLogs", "status");
    private static final Set<String> SORTS = Set.of(
            "id", "createdAt", "updatedAt", "receiptNo", "tripId", "yardLocationId",
            "receivedAt", "receivedBy", "totalLogs", "totalM3", "status", "logsExpected", "logsRejected");
    private static final Set<String> SEARCH = Set.of("receiptNo");
    private static final Set<String> OPEN = Set.of("PENDING", "IN_PROGRESS", "DRAFT");
    private static final Set<String> ARRIVED = Set.of("DELIVERED", "DISCREPANCY");
    private static final Set<String> RECEIVABLE = Set.of("ACTIVE", "IN_TRANSIT");
    private static final BigDecimal ZERO_VOLUME = new BigDecimal("0.000");

    private final LogReceiptRepository receipts;
    private final LogReceiptLineRepository lines;
    private final ReferenceGenerator references;
    private final TripService trips;
    private final TimberLogService timberLogs;
    private final FelledTreeService felledTrees;
    private final WorkOrderService workOrders;
    private final LocationService locations;
    private final VolumeSettingService volumeSettings;

    public LogReceiptService(LogReceiptRepository repository, AuditService audit, ReferenceGenerator references,
            LogReceiptLineRepository lines, TripService trips, TimberLogService timberLogs,
            FelledTreeService felledTrees, WorkOrderService workOrders, LocationService locations,
            VolumeSettingService volumeSettings) {
        super(repository, audit);
        this.receipts = repository;
        this.references = references;
        this.lines = lines;
        this.trips = trips;
        this.timberLogs = timberLogs;
        this.felledTrees = felledTrees;
        this.workOrders = workOrders;
        this.locations = locations;
        this.volumeSettings = volumeSettings;
    }

    @Override
    protected String auditName() {
        return "sawmill.log_receipts";
    }

    @Override
    protected LogReceipt newEntity() {
        return new LogReceipt();
    }

    @Override
    protected void apply(LogReceiptRequest request, LogReceipt entity) {
        LogReceiptMapper.apply(request, entity);
    }

    @Override
    protected LogReceiptResponse toResponse(LogReceipt entity) {
        return LogReceiptMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(LogReceiptRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(LogReceipt receipt, LogReceiptRequest request) {
        requireId(receipt.getTripId(), "trip");
        requireId(receipt.getYardLocationId(), "yard location");
        if (receipts.existsByTripId(receipt.getTripId())) {
            throw conflict("A receipt already exists for this delivery trip.");
        }

        Set<Long> expected = manifest(receipt.getTripId());
        validateYard(receipt.getYardLocationId());

        receipt.setReceiptNo(references.next("LR"));
        receipt.setReceivedBy(CurrentUser.requireId());
        receipt.setLogsExpected(expected.size());
        receipt.setLogsRejected(0);
        receipt.setTotalLogs(0);
        receipt.setTotalM3(ZERO_VOLUME);
        receipt.setStatus("PENDING");
    }

    /** The trip is fixed; the yard can change only before an active log has been added. */
    @Override
    @Transactional
    public LogReceiptResponse update(Long id, LogReceiptRequest request) {
        LogReceipt receipt = lockReceipt(id);
        requireOpen(receipt);
        checkVersion(receipt, request.version());

        if (request.tripId() != null && !Objects.equals(receipt.getTripId(), request.tripId())) {
            throw validation("The delivery trip of an existing receipt cannot be changed.");
        }
        if (request.yardLocationId() != null && !Objects.equals(receipt.getYardLocationId(), request.yardLocationId())
                && !lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(id).isEmpty()) {
            throw conflict("Remove the verified logs before changing the receipt yard.");
        }

        return super.update(id, request);
    }

    @Override
    protected void beforeUpdate(LogReceipt receipt, LogReceiptRequest request) {
        requireOpen(receipt);
        validateYard(receipt.getYardLocationId());
        refreshTotals(receipt);
    }

    /** Final confirmation requires the receiving and stock-posting services to complete atomically. */
    @Transactional
    public LogReceiptResponse confirm(Long id, ActionRequest body) {
        LogReceipt receipt = lockReceipt(id);
        requireOpen(receipt);
        checkVersion(receipt, body.version());

        // TODO(FR-24): after FR-17/FR-31 expose their write contracts, revalidate the full receipt,
        // mark each log RECEIVED, post its stock movement and transition to COMPLETED in one transaction.
        // A status-only confirmation would incorrectly show timber as available for processing.
        throw new NotImplementedYetException("FR-24", "POST /sawmill/log-receiving/{id}/confirm");
    }

    /** Return only verified, non-voided lines for the receiving screen. */
    @Transactional(readOnly = true)
    public List<LogReceiptLineResponse> listLines(Long id) {
        load(id);
        return lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(id).stream()
                .map(LogReceiptLineMapper::toResponse).toList();
    }

    /** Verify a manifest log and add it to the open receipt with an authoritative volume. */
    @Transactional
    public LogReceiptLineResponse addLogReceiptLine(Long id, LogReceiptLineRequest request) {
        LogReceipt receipt = lockReceipt(id);
        requireOpen(receipt);
        requireId(request.logId(), "log");
        validateYard(receipt.getYardLocationId());
        Set<Long> expected = manifest(receipt.getTripId());

        if (!expected.contains(request.logId())) {
            throw validation("The log is not assigned to this delivery trip.");
        }
        if (lines.existsByLogIdAndVoidedFalse(request.logId())) {
            throw conflict("The log is already on a receipt.");
        }

        TimberLogResponse log = timberLogs.get(request.logId());
        if (!RECEIVABLE.contains(log.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "The log cannot be received in its current status: " + log.status());
        }

        checkTraceability(log);
        BigDecimal volume = ReceiptVolume.calculate(log, volumeSettings.current());
        requireMatch(request.lengthM(), log.lengthM(), "length");
        requireMatch(request.girthCm(), log.midGirthCm(), "girth");
        requireMatch(request.volumeM3(), volume, "volume");
        if (request.grade() != null && !Objects.equals(request.grade(), log.grade())) {
            throw validation("The grade must match the registered log.");
        }

        LogReceiptResponse before = toResponse(receipt);
        LogReceiptLine child = new LogReceiptLine();
        LogReceiptLineMapper.apply(request, child);
        child.setReceiptId(id);
        child.setLengthM(log.lengthM());
        child.setGirthCm(log.midGirthCm());
        child.setVolumeM3(volume);
        child.setGrade(log.grade());

        child = lines.saveAndFlush(child);
        LogReceiptLineResponse out = LogReceiptLineMapper.toResponse(child);
        audit.record("CREATE", "sawmill.log_receipt_lines", child.getId(), null, out);

        refreshTotals(receipt);
        LogReceipt saved = receipts.saveAndFlush(receipt);
        audit.record("UPDATE", auditName(), saved.getId(), before, toResponse(saved));
        return out;
    }

    /** Remove a verified line from an open receipt; the reason is optional (BR-09). */
    @Transactional
    public LogReceiptLineResponse voidLine(Long receiptId, Long lineId, ActionRequest body) {
        LogReceipt receipt = lockReceipt(receiptId);
        requireOpen(receipt);

        LogReceiptLine line = lines.findByIdAndReceiptId(lineId, receiptId)
                .orElseThrow(() -> new NotFoundException("sawmill.log_receipt_lines", lineId));
        if (body.version() == null) {
            throw validation("version is required");
        }
        if (!body.version().equals(line.getVersion())) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT,
                    "The receipt line changed. Reload it and try again.");
        }
        String reason = body.reason() == null || body.reason().isBlank()
                ? null : body.reason().strip();
        if (reason != null && reason.length() > 4000) {
            throw validation("The removal reason must be at most 4000 characters.");
        }
        if (line.isVoided()) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "This receipt line has already been removed.");
        }

        LogReceiptResponse beforeReceipt = toResponse(receipt);
        LogReceiptLineResponse beforeLine = LogReceiptLineMapper.toResponse(line);

        line.setVoided(true);
        line.setVoidReason(reason);
        LogReceiptLine savedLine = lines.saveAndFlush(line);
        LogReceiptLineResponse out = LogReceiptLineMapper.toResponse(savedLine);
        audit.record("VOID", "sawmill.log_receipt_lines", lineId, beforeLine, out);

        refreshTotals(receipt);
        LogReceipt saved = receipts.saveAndFlush(receipt);
        audit.record("UPDATE", auditName(), receiptId, beforeReceipt, toResponse(saved));
        return out;
    }

    private LogReceipt lockReceipt(Long id) {
        return receipts.findForUpdate(id).orElseThrow(() -> new NotFoundException(auditName(), id));
    }

    private void requireOpen(LogReceipt receipt) {
        if (!OPEN.contains(receipt.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "A completed receipt cannot be changed.");
        }
    }

    private Set<Long> manifest(Long tripId) {
        requireId(tripId, "trip");
        TripResponse trip = trips.get(tripId);
        if (!ARRIVED.contains(trip.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "The delivery trip must have arrived first.");
        }

        Set<Long> expected = new HashSet<>();
        for (TripLogResponse row : trips.listLogs(tripId)) {
            if (row.logId() == null || row.logId() <= 0 || !expected.add(row.logId())) {
                throw conflict("The trip manifest contains an invalid or duplicate log.");
            }
        }
        if (expected.isEmpty()) {
            throw validation("The trip has no assigned logs.");
        }
        return expected;
    }

    private void validateYard(Long yardId) {
        requireId(yardId, "yard location");
        LocationResponse yard = locations.get(yardId);
        if (!Boolean.TRUE.equals(yard.active()) || !"YARD".equals(yard.type())) {
            throw validation("Select an active log yard.");
        }
    }

    private void checkTraceability(TimberLogResponse log) {
        if (log.felledTreeId() == null) {
            LogTraceabilityRule.check(null, null);
        }

        FelledTreeResponse tree = felledTrees.get(log.felledTreeId());
        Long permitId = tree.workOrderId() == null ? null : workOrders.ref(tree.workOrderId())
                .map(WorkOrderService.WorkOrderRef::permitId).orElse(null);
        LogTraceabilityRule.check(log.felledTreeId(), permitId);
    }

    private void refreshTotals(LogReceipt receipt) {
        Set<Long> expected = manifest(receipt.getTripId());
        List<LogReceiptLine> active = lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(receipt.getId());
        BigDecimal total = ZERO_VOLUME;
        for (LogReceiptLine line : active) {
            if (!expected.contains(line.getLogId())) {
                throw conflict("A verified log is no longer on the trip manifest. Review the receipt.");
            }
            if (line.getVolumeM3() == null || line.getVolumeM3().signum() <= 0) {
                throw conflict("A receipt line has an invalid volume. Review the receipt.");
            }
            total = total.add(line.getVolumeM3());
        }
        if (total.precision() - total.scale() > 9) {
            throw validation("The total receipt volume exceeds the supported range.");
        }

        receipt.setLogsExpected(expected.size());
        receipt.setTotalLogs(active.size());
        receipt.setTotalM3(total);
        receipt.setStatus(active.isEmpty() ? "PENDING" : "IN_PROGRESS");
    }

    private static void requireId(Long id, String field) {
        if (id == null || id <= 0) {
            throw validation("Select a valid " + field + ".");
        }
    }

    private static void requireMatch(BigDecimal supplied, BigDecimal registered, String field) {
        if (supplied != null && (registered == null || supplied.compareTo(registered) != 0)) {
            throw validation("The " + field + " must match the registered log.");
        }
    }

    private static ApiException validation(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }

    private static ApiException conflict(String message) {
        return new ApiException(PlatformErrorCode.DATA_CONFLICT, message);
    }
}
