package lk.timbertrack.sawmill.fr25_processing_orders.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lk.timbertrack.businessrules.br05_no_negative_stock.StockAvailabilityRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogResponse;
import lk.timbertrack.felling.fr17_log_tags.service.TimberLogService;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemResponse;
import lk.timbertrack.inventory.fr29_stock_overview.service.StockItemService;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationResponse;
import lk.timbertrack.inventory.fr30_stock_by_location.service.LocationService;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.AvailableLogResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.PlannedOutput;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingInput;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingOrder;
import lk.timbertrack.sawmill.fr25_processing_orders.repository.PlannedOutputRepository;
import lk.timbertrack.sawmill.fr25_processing_orders.repository.ProcessingInputRepository;
import lk.timbertrack.sawmill.fr25_processing_orders.repository.ProcessingOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-25 draft management, stock-selection checks and planned-output validation. */
@Service
public class ProcessingOrderService extends CrudService<ProcessingOrder, ProcessingOrderRequest, ProcessingOrderResponse> {

    private static final Set<String> FILTERS = Set.of("orderNo", "machineId", "speciesId", "salesOrderId",
            "plannedDate", "status", "supervisorId", "locationId", "operatorId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "orderNo", "machineId",
            "speciesId", "salesOrderId", "plannedDate", "targetOutputM3", "status", "supervisorId",
            "locationId", "operatorId");
    private static final Set<String> SEARCH = Set.of("orderNo");

    private final ProcessingOrderRepository orders;
    private final ReferenceGenerator references;
    private final ProcessingInputRepository inputs;
    private final PlannedOutputRepository outputs;
    private final TimberLogService timberLogs;
    private final StockItemService stockItems;
    private final LocationService locations;
    private final ProcessingStock stock;

    public ProcessingOrderService(ProcessingOrderRepository repository, AuditService audit,
            ReferenceGenerator references, ProcessingInputRepository inputs, PlannedOutputRepository outputs,
            TimberLogService timberLogs, StockItemService stockItems, LocationService locations, ProcessingStock stock) {
        super(repository, audit);
        this.orders = repository;
        this.references = references;
        this.inputs = inputs;
        this.outputs = outputs;
        this.timberLogs = timberLogs;
        this.stockItems = stockItems;
        this.locations = locations;
        this.stock = stock;
    }

    @Override
    protected String auditName() {
        return "sawmill.processing_orders";
    }

    @Override
    protected ProcessingOrder newEntity() {
        return new ProcessingOrder();
    }

    @Override
    protected void apply(ProcessingOrderRequest request, ProcessingOrder entity) {
        ProcessingOrderMapper.apply(request, entity);
    }

    @Override
    protected ProcessingOrderResponse toResponse(ProcessingOrder entity) {
        return ProcessingOrderMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ProcessingOrderRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() { return FILTERS; }

    @Override
    protected Set<String> sortFields() { return SORTS; }

    @Override
    protected Set<String> searchFields() { return SEARCH; }

    @Override
    protected void beforeCreate(ProcessingOrder e, ProcessingOrderRequest r) {
        validateHeader(e);
        e.setOrderNo(references.next("PRC"));
        e.setStatus("DRAFT");
    }

    @Override
    @Transactional
    public ProcessingOrderResponse update(Long id, ProcessingOrderRequest request) {
        requireEditableDraft(lockOrder(id));
        return super.update(id, request);
    }

    @Override
    protected void beforeUpdate(ProcessingOrder e, ProcessingOrderRequest r) {
        requireDraft(e);
        validateHeader(e);
    }

    /** Selection is a read-only check, never a physical stock reservation. */
    @Transactional(readOnly = true)
    public AvailableLogResponse availableLog(Long logId) {
        return validateCandidate(logId);
    }

    /** Reserves every selected log in stock; the order is then NOT_STARTED. */
    @Transactional
    public ProcessingOrderResponse release(Long id, ActionRequest body) {
        ProcessingOrder order = lockOrder(id);
        checkVersion(order, body.version());
        requireDraft(order);
        validateHeader(order);
        if (order.getPlannedDate() == null || order.getLocationId() == null || order.getOperatorId() == null) {
            throw validation("Select a planned date, mill location and operator before releasing.");
        }
        List<ProcessingInput> selected = activeInputs(id);
        if (selected.isEmpty()) {
            throw validation("Select at least one received log.");
        }
        for (ProcessingInput input : selected) {
            AvailableLogResponse candidate = validateCandidate(input.getLogId());
            if (input.getVolumeM3() == null || input.getVolumeM3().compareTo(candidate.volumeM3()) != 0) {
                throw conflict("A selected log's volume changed. Remove it and select it again.");
            }
        }
        BigDecimal total = sumInputs(selected);
        if (order.getTargetOutputM3() != null && order.getTargetOutputM3().compareTo(total) > 0) {
            throw validation("Target output cannot exceed input volume.");
        }
        requireWithinInput(sumOutputs(activeOutputs(id)), total);
        for (ProcessingInput input : selected) {
            stock.reserve(input.getLogId(), input.getVolumeM3());
            input.setAllocated(true);
        }
        inputs.saveAllAndFlush(selected);
        return transition(id, body, "release", Set.of("DRAFT"), "NOT_STARTED", false, e -> { });
    }

    /** Issues the reserved logs to the mill. */
    @Transactional
    public ProcessingOrderResponse start(Long id, ActionRequest body) {
        ProcessingOrder order = lockOrder(id);
        checkVersion(order, body.version());
        requireStatus(order, Set.of("NOT_STARTED"), "start");
        List<ProcessingInput> selected = activeInputs(id);
        if (selected.isEmpty()) {
            throw validation("This order has no input logs.");
        }
        for (ProcessingInput input : selected) {
            stock.issue(id, input.getLogId(), input.getVolumeM3());
            input.setIssuedAt(Instant.now());
        }
        inputs.saveAllAndFlush(selected);
        return transition(id, body, "start", Set.of("NOT_STARTED"), "IN_PROGRESS", false, e -> { });
    }

    /** Needs a POSTED production output (FR-26); the input logs become PROCESSED. */
    @Transactional
    public ProcessingOrderResponse complete(Long id, ActionRequest body) {
        ProcessingOrder order = lockOrder(id);
        checkVersion(order, body.version());
        requireStatus(order, Set.of("IN_PROGRESS"), "complete");
        stock.requirePostedOutput(id);
        stock.markProcessed(activeInputs(id).stream().map(ProcessingInput::getLogId).toList());
        return transition(id, body, "complete", Set.of("IN_PROGRESS"), "COMPLETED", false, e -> { });
    }

    /** A draft, or a released order that has not started (its reservations are freed). */
    @Transactional
    public ProcessingOrderResponse cancel(Long id, ActionRequest body) {
        ProcessingOrder order = lockOrder(id);
        checkVersion(order, body.version());
        requireStatus(order, Set.of("DRAFT", "NOT_STARTED"), "cancel");
        requireReason(body);
        String reason = body.reason().trim();
        if (reason.length() > 1000) {
            throw validation("Cancellation reason cannot exceed 1000 characters.");
        }
        if ("NOT_STARTED".equals(order.getStatus())) {
            List<ProcessingInput> selected = activeInputs(id).stream().filter(ProcessingInput::isAllocated).toList();
            for (ProcessingInput input : selected) {
                stock.release(input.getLogId(), input.getVolumeM3());
                input.setAllocated(false);
            }
            inputs.saveAllAndFlush(selected);
        }
        return transition(id, body, "cancel", Set.of("DRAFT", "NOT_STARTED"), "CANCELLED", false,
                e -> e.setCancelReason(reason));
    }

    @Transactional(readOnly = true)
    public List<ProcessingInputResponse> listInputs(Long id) {
        load(id);
        return activeInputs(id).stream().map(ProcessingInputMapper::toResponse).toList();
    }

    @Transactional
    public ProcessingInputResponse addProcessingInput(Long id, ProcessingInputRequest request) {
        requireEditableDraft(lockOrder(id));
        if (request == null || request.logId() == null || request.logId() <= 0L) {
            throw validation("Select a valid log.");
        }
        if (inputs.existsByOrderIdAndLogIdAndVoidedFalse(id, request.logId())) {
            throw conflict("This log is already selected in the order.");
        }
        AvailableLogResponse candidate = validateCandidate(request.logId());
        if (request.volumeM3() != null && request.volumeM3().compareTo(candidate.volumeM3()) != 0) {
            throw validation("Input volume must match the registered log volume.");
        }
        ProcessingInput child = new ProcessingInput();
        child.setOrderId(id);
        child.setLogId(candidate.logId());
        child.setVolumeM3(candidate.volumeM3());
        // A draft does not issue or allocate a log.
        ProcessingInput saved = inputs.saveAndFlush(child);
        ProcessingInputResponse out = ProcessingInputMapper.toResponse(saved);
        audit.record("CREATE", "sawmill.processing_inputs", saved.getId(), null, out);
        return out;
    }

    @Transactional
    public ProcessingInputResponse voidInput(Long id, Long inputId, ActionRequest body) {
        requireEditableDraft(lockOrder(id));
        ProcessingInput input = inputs.findById(inputId)
                .filter(e -> Objects.equals(id, e.getOrderId()))
                .orElseThrow(() -> new NotFoundException("sawmill.processing_inputs", inputId));
        if (input.isVoided() || input.isAllocated()) {
            throw conflict("This input cannot be removed.");
        }
        checkChildVersion(input.getVersion(), body.version());
        BigDecimal remaining = sumInputs(activeInputs(id).stream()
                .filter(e -> !Objects.equals(e.getId(), inputId)).toList());
        requireWithinInput(sumOutputs(activeOutputs(id)), remaining);
        ProcessingInputResponse before = ProcessingInputMapper.toResponse(input);
        input.setVoided(true);
        ProcessingInputResponse after = ProcessingInputMapper.toResponse(inputs.saveAndFlush(input));
        audit.record("VOID", "sawmill.processing_inputs", inputId, before, after);
        return after;
    }

    @Transactional(readOnly = true)
    public List<PlannedOutputResponse> listPlannedOutputs(Long id) {
        load(id);
        return activeOutputs(id).stream().map(PlannedOutputMapper::toResponse).toList();
    }

    @Transactional
    public PlannedOutputResponse addPlannedOutput(Long id, PlannedOutputRequest request) {
        requireEditableDraft(lockOrder(id));
        PlannedOutput child = new PlannedOutput();
        child.setOrderId(id);
        applyOutput(request, child);
        requireWithinInput(sumOutputs(activeOutputs(id)).add(child.getVolumeM3()), sumInputs(activeInputs(id)));
        PlannedOutput saved = outputs.saveAndFlush(child);
        PlannedOutputResponse out = PlannedOutputMapper.toResponse(saved);
        audit.record("CREATE", "sawmill.planned_outputs", saved.getId(), null, out);
        return out;
    }

    @Transactional
    public PlannedOutputResponse updatePlannedOutput(Long id, Long outputId, PlannedOutputRequest request) {
        requireEditableDraft(lockOrder(id));
        PlannedOutput child = loadActiveOutput(id, outputId);
        checkChildVersion(child.getVersion(), request.version());
        PlannedOutputResponse before = PlannedOutputMapper.toResponse(child);
        BigDecimal other = sumOutputs(activeOutputs(id).stream()
                .filter(e -> !Objects.equals(e.getId(), outputId)).toList());
        applyOutput(request, child);
        requireWithinInput(other.add(child.getVolumeM3()), sumInputs(activeInputs(id)));
        PlannedOutputResponse after = PlannedOutputMapper.toResponse(outputs.saveAndFlush(child));
        audit.record("UPDATE", "sawmill.planned_outputs", outputId, before, after);
        return after;
    }

    @Transactional
    public PlannedOutputResponse voidPlannedOutput(Long id, Long outputId, ActionRequest body) {
        requireEditableDraft(lockOrder(id));
        PlannedOutput child = loadActiveOutput(id, outputId);
        checkChildVersion(child.getVersion(), body.version());
        PlannedOutputResponse before = PlannedOutputMapper.toResponse(child);
        child.setVoided(true);
        PlannedOutputResponse after = PlannedOutputMapper.toResponse(outputs.saveAndFlush(child));
        audit.record("VOID", "sawmill.planned_outputs", outputId, before, after);
        return after;
    }

    private AvailableLogResponse validateCandidate(Long logId) {
        if (logId == null || logId <= 0L) {
            throw validation("Select a valid log.");
        }
        TimberLogResponse log = timberLogs.get(logId);
        if (!"RECEIVED".equals(log.status())) {
            throw conflict("Only received logs can be selected.");
        }
        if (inputs.existsByLogIdAndAllocatedTrueAndVoidedFalse(logId)) {
            throw conflict("This log is allocated to another processing order.");
        }
        BigDecimal volume;
        try {
            volume = PlannedOutputVolume.normalize(log.volumeM3());
        } catch (IllegalArgumentException ex) {
            throw validation("The registered log has no valid volume.");
        }
        // Through the inventory service, never its repository. More than one row is ambiguous.
        List<StockItemResponse> stock = stockItems.list(new PageQuery(1, 2, null, null),
                Map.of("logId", logId.toString())).items();
        if (stock.size() != 1) {
            throw conflict("The received log must have exactly one stock item.");
        }
        StockItemResponse item = stock.get(0);
        StockAvailabilityRule.check(item.onHandM3(), item.reservedM3(), volume);
        if (!"AVAILABLE".equals(item.status()) && !"LOW_STOCK".equals(item.status())) {
            throw conflict("The log is not available in stock.");
        }
        if (item.reservedQty() != null && item.reservedQty() > 0) {
            throw conflict("The log quantity is already reserved.");
        }
        if (item.onHandM3().compareTo(volume) != 0 || item.locationId() == null) {
            throw conflict("The stock volume or location does not match the received log.");
        }
        return new AvailableLogResponse(logId, log.logNo(), log.speciesId(), item.id(), item.locationId(), volume);
    }

    private void validateHeader(ProcessingOrder order) {
        for (Long value : new Long[]{order.getMachineId(), order.getSpeciesId(), order.getSalesOrderId(),
                order.getSupervisorId(), order.getLocationId(), order.getOperatorId()}) {
            if (value != null && value <= 0L) {
                throw validation("IDs must be positive.");
            }
        }
        if (order.getDraftStep() != null && (order.getDraftStep() < 0 || order.getDraftStep() > 2)) {
            throw validation("Draft step must be between 0 and 2.");
        }
        BigDecimal target = order.getTargetOutputM3();
        if (target != null && (target.signum() < 0 || target.scale() > 3
                || target.compareTo(new BigDecimal("999999999.999")) > 0)) {
            throw validation("Enter a valid target volume in m³.");
        }
        if (order.getLocationId() != null) {
            LocationResponse location = locations.get(order.getLocationId());
            if (!Boolean.TRUE.equals(location.active()) || !"MILL".equals(location.type())) {
                throw validation("Select an active mill location.");
            }
        }
    }

    private void applyOutput(PlannedOutputRequest request, PlannedOutput output) {
        String product = request.product() == null ? "" : request.product().trim();
        String grade = request.grade() == null ? "" : request.grade().trim().toUpperCase(Locale.ROOT);
        if (product.isBlank() || product.length() > 255) {
            throw validation("Enter a product name.");
        }
        boolean bulk = product.toLowerCase(Locale.ROOT).startsWith("by-product:");
        BigDecimal volume;
        try {
            if (bulk) {
                if (product.substring(product.indexOf(':') + 1).isBlank()
                        || !zeroOrMissing(request.lengthM()) || !zeroOrMissing(request.widthMm())
                        || !zeroOrMissing(request.thicknessMm()) || (request.quantity() != null && request.quantity() != 0)
                        || (!grade.isEmpty() && !"N/A".equals(grade))) {
                    throw new IllegalArgumentException("Use a named by-product and bulk volume only.");
                }
                volume = PlannedOutputVolume.normalize(request.volumeM3());
                grade = "N/A";
            } else {
                if (!Set.of("A", "B", "C").contains(grade)) {
                    throw new IllegalArgumentException("Select grade A, B or C.");
                }
                volume = PlannedOutputVolume.calculate(request.lengthM(), request.widthMm(), request.thicknessMm(), request.quantity());
                if (request.volumeM3() != null && PlannedOutputVolume.normalize(request.volumeM3()).compareTo(volume) != 0) {
                    throw new IllegalArgumentException("Planned volume must match the calculated volume.");
                }
            }
        } catch (IllegalArgumentException ex) {
            throw validation(ex.getMessage());
        }
        output.setProduct(product);
        output.setSize(request.size());
        output.setGrade(grade);
        output.setLengthM(bulk ? BigDecimal.ZERO : request.lengthM());
        output.setWidthMm(bulk ? BigDecimal.ZERO : request.widthMm());
        output.setThicknessMm(bulk ? BigDecimal.ZERO : request.thicknessMm());
        output.setQuantity(bulk ? 0 : request.quantity());
        output.setVolumeM3(volume);
    }

    private static boolean zeroOrMissing(BigDecimal value) {
        return value == null || value.signum() == 0;
    }

    private ProcessingOrder lockOrder(Long id) {
        return orders.findLockedById(id).orElseThrow(() -> new NotFoundException(auditName(), id));
    }

    private PlannedOutput loadActiveOutput(Long orderId, Long outputId) {
        return outputs.findById(outputId).filter(e -> Objects.equals(orderId, e.getOrderId()) && !e.isVoided())
                .orElseThrow(() -> new NotFoundException("sawmill.planned_outputs", outputId));
    }

    private List<ProcessingInput> activeInputs(Long id) {
        return inputs.findByOrderIdAndVoidedFalseOrderByIdAsc(id);
    }

    private List<PlannedOutput> activeOutputs(Long id) {
        return outputs.findByOrderIdAndVoidedFalseOrderByIdAsc(id);
    }

    private static BigDecimal sumInputs(List<ProcessingInput> lines) {
        return lines.stream().map(ProcessingInput::getVolumeM3).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal sumOutputs(List<PlannedOutput> lines) {
        return lines.stream().map(PlannedOutput::getVolumeM3).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void requireWithinInput(BigDecimal output, BigDecimal input) {
        if (output.compareTo(input) > 0) {
            throw validation("Total planned output cannot exceed selected input volume.");
        }
    }

    private void requireEditableDraft(ProcessingOrder order) {
        requireDraft(order);
        if (activeInputs(order.getId()).stream().anyMatch(ProcessingInput::isAllocated)) {
            throw conflict("This draft has an existing stock allocation.");
        }
    }

    private static void requireDraft(ProcessingOrder order) {
        requireStatus(order, Set.of("DRAFT"), "edit");
    }

    private static void requireStatus(ProcessingOrder order, Set<String> allowed, String action) {
        if (!allowed.contains(order.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Cannot " + action + " an order in " + order.getStatus() + ".");
        }
    }

    private static void checkChildVersion(Long current, Long provided) {
        if (provided == null) {
            throw validation("version is required");
        }
        if (!Objects.equals(current, provided)) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This row changed. Reload and try again.");
        }
    }

    private static ApiException validation(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }

    private static ApiException conflict(String message) {
        return new ApiException(PlatformErrorCode.DATA_CONFLICT, message);
    }

}
