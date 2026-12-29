package lk.timbertrack.inventory.fr32_stock_take_alerts.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.businessrules.br09_no_delete.NoDeletePolicy;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemResponse;
import lk.timbertrack.inventory.fr29_stock_overview.service.StockItemService;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentResponse;
import lk.timbertrack.inventory.fr31_stock_movements.service.StockAdjustmentService;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.domain.StockTakeCount;
import lk.timbertrack.inventory.fr32_stock_take_alerts.domain.StockTakeSession;
import lk.timbertrack.inventory.fr32_stock_take_alerts.repository.StockTakeCountRepository;
import lk.timbertrack.inventory.fr32_stock_take_alerts.repository.StockTakeSessionRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-32 Stock take and alerts: business logic for inventory.stock_take_sessions.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class StockTakeService extends CrudService<StockTakeSession, StockTakeRequest, StockTakeResponse> {

    private static final Set<String> FILTERS = Set.of("sessionNo", "locationId", "countDate", "status", "startedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "sessionNo", "locationId", "countDate", "status", "startedBy");
    private static final Set<String> SEARCH = Set.of("sessionNo");

    private final ReferenceGenerator references;
    private final StockTakeCountRepository stockTakeCountRepository;
    private final StockItemService stockItemService;
    private final StockAdjustmentService stockAdjustmentService;
    private final JdbcTemplate jdbc;

    public StockTakeService(
            StockTakeSessionRepository repository,
            AuditService audit,
            ReferenceGenerator references,
            StockTakeCountRepository stockTakeCountRepository,
            StockItemService stockItemService,
            StockAdjustmentService stockAdjustmentService,
            JdbcTemplate jdbc) {
        super(repository, audit);
        this.references = references;
        this.stockTakeCountRepository = stockTakeCountRepository;
        this.stockItemService = stockItemService;
        this.stockAdjustmentService = stockAdjustmentService;
        this.jdbc = jdbc;
    }

    @Override
    protected String auditName() {
        return "inventory.stock_take_sessions";
    }

    @Override
    protected StockTakeSession newEntity() {
        return new StockTakeSession();
    }

    @Override
    protected void apply(StockTakeRequest request, StockTakeSession entity) {
        StockTakeMapper.apply(request, entity);
    }

    @Override
    protected StockTakeResponse toResponse(StockTakeSession entity) {
        return StockTakeMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(StockTakeRequest request) {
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
    protected void beforeCreate(StockTakeSession e, StockTakeRequest r) {
        validateActiveLocation(e.getLocationId());
        if (e.getSessionNo() == null) {
            e.setSessionNo(references.next("STK"));
        }
        e.setStartedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(StockTakeSession e, StockTakeRequest r) {
        if (!"OPEN".equals(e.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Only an OPEN stock take session can be edited");
        }
        if (r.locationId() != null) {
            validateActiveLocation(r.locationId());
        }
    }

    /**
     * Submit the counts.
     * Status: OPEN -> SUBMITTED.
     */
    @Transactional
    public StockTakeResponse submit(Long id, ActionRequest body) {
        StockTakeSession session = load(id);
        List<StockTakeCount> counts = stockTakeCountRepository.findBySessionIdOrderByIdAsc(session.getId());
        if (counts.isEmpty()) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Add at least one stock count before submitting the session");
        }
        return transition(id, body, "submit", Set.of("OPEN"), "SUBMITTED", false, e -> { });
    }

    /**
     * Approve: create a stock adjustment for each variance (BR-09). BR-07 maker-checker.
     * Status: SUBMITTED -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public StockTakeResponse approve(Long id, ActionRequest body) {
        StockTakeSession session = load(id);
        Long approverId = CurrentUser.idOrNull();
        // BR-07: explicit maker-checker check before status changes
        MakerCheckerRule.check(session.getCreatedBy(), approverId);
        if (session.getStartedBy() != null && !Objects.equals(session.getStartedBy(), session.getCreatedBy())) {
            MakerCheckerRule.check(session.getStartedBy(), approverId);
        }

        
// BR-09: never delete stock differences — create an adjustment record for every non-zero variance
        Objects.requireNonNull(NoDeletePolicy.MESSAGE);

        return transition(id, body, "approve", Set.of("SUBMITTED"), "APPROVED", false, e -> {
            List<StockTakeCount> counts = stockTakeCountRepository.findBySessionIdOrderByIdAsc(e.getId());
            for (StockTakeCount count : counts) {
                BigDecimal variance = count.getVarianceM3();
                if (variance != null && variance.compareTo(BigDecimal.ZERO) != 0 && count.getAdjustmentId() == null) {
                    if (count.getItemId() == null) {
                        throw new ApiException(
                                PlatformErrorCode.VALIDATION_FAILED,
                                "Cannot approve variance count without a linked stock item");
                    }
                    String note = "Stock take " + e.getSessionNo()
                            + (body != null && body.reason() != null && !body.reason().isBlank()
                                    ? " - " + body.reason().trim()
                                    : "");
                    StockAdjustmentResponse createdAdjustment = stockAdjustmentService.create(
                            new StockAdjustmentRequest(
                                    count.getItemId(),
                                    "COUNT_CORRECTION",
                                    variance,
                                    "STOCK_TAKE_VARIANCE",
                                    note,
                                    null,
                                    null));
                    count.setAdjustmentId(createdAdjustment.id());
                    if (body != null && body.reason() != null && !body.reason().isBlank()) {
                        count.setDecisionReason(body.reason().trim());
                    }
                    stockTakeCountRepository.save(count);
                }
            }
        });
    }

    /** inventory.stock_take_counts rows under one stock_take_sessions row. */
    @Transactional(readOnly = true)
    public List<StockTakeCountResponse> listCounts(Long id) {
        load(id);
        return stockTakeCountRepository.findBySessionIdOrderByIdAsc(id).stream().map(StockTakeCountMapper::toResponse).toList();
    }

    /** Adds one inventory.stock_take_counts row under a stock_take_sessions row. */
    @Transactional
    public StockTakeCountResponse addStockTakeCount(Long id, StockTakeCountRequest request) {
        StockTakeSession parent = load(id);
        if (!"OPEN".equals(parent.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Counts can only be added to an OPEN stock take session");
        }

        StockItemResponse item = stockItemService.get(request.itemId());
        BigDecimal systemM3 = request.systemM3() != null
                ? request.systemM3()
                : (item.onHandM3() != null ? item.onHandM3() : BigDecimal.ZERO);
        BigDecimal physicalM3 = request.physicalM3();
        BigDecimal varianceM3 = request.varianceM3() != null
                ? request.varianceM3()
                : physicalM3.subtract(systemM3).setScale(3, RoundingMode.HALF_UP);
        BigDecimal variancePct = request.variancePct() != null
                ? request.variancePct()
                : computeVariancePct(systemM3, varianceM3);
        BigDecimal thresholdM3 = request.minThresholdM3() != null
                ? request.minThresholdM3()
                : item.minThresholdM3();

        StockTakeCount child = new StockTakeCount();
        StockTakeCountMapper.apply(request, child);
        child.setSessionId(id);
        child.setSystemM3(systemM3);
        child.setPhysicalM3(physicalM3);
        child.setVarianceM3(varianceM3);
        child.setVariancePct(variancePct);
        child.setMinThresholdM3(thresholdM3);
        // Never taken from the request: BR-07 relies on knowing who really counted.
        child.setCountedBy(CurrentUser.idOrNull());
        if (child.getCountedAt() == null) {
            child.setCountedAt(Instant.now());
        }
        child.setStatus(resolveCountStatus(physicalM3, varianceM3, thresholdM3));

        child = stockTakeCountRepository.saveAndFlush(child);
        StockTakeCountResponse out = StockTakeCountMapper.toResponse(child);
        audit.record("CREATE", "inventory.stock_take_counts", child.getId(), null, out);
        return out;
    }

    private void validateActiveLocation(Long locationId) {
        if (locationId == null) {
            return;
        }
        List<Boolean> activeFlags = jdbc.query(
                "SELECT active FROM inventory.locations WHERE id = ?",
                (rs, rowNum) -> rs.getBoolean("active"),
                locationId);
        if (activeFlags.isEmpty()) {
            throw new NotFoundException("inventory.locations", locationId);
        }
        if (!Boolean.TRUE.equals(activeFlags.get(0))) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Stock take session cannot be created for an inactive location");
        }
    }

    private static BigDecimal computeVariancePct(BigDecimal systemM3, BigDecimal varianceM3) {
        if (systemM3 == null || systemM3.compareTo(BigDecimal.ZERO) == 0) {
            return varianceM3.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : new BigDecimal("100.00");
        }
        BigDecimal pct = varianceM3
                .multiply(new BigDecimal("100"))
                .divide(systemM3, 2, RoundingMode.HALF_UP);
        if (pct.compareTo(new BigDecimal("999.99")) > 0) {
            return new BigDecimal("999.99");
        }
        if (pct.compareTo(new BigDecimal("-999.99")) < 0) {
            return new BigDecimal("-999.99");
        }
        return pct;
    }

    private static String resolveCountStatus(BigDecimal physicalM3, BigDecimal varianceM3, BigDecimal thresholdM3) {
        if (varianceM3 != null && varianceM3.compareTo(BigDecimal.ZERO) != 0) {
            return "VARIANCE";
        }
        if (thresholdM3 != null && physicalM3 != null && physicalM3.compareTo(thresholdM3) < 0) {
            return "LOW_STOCK";
        }
        return "MATCHED";
    }
}

