package lk.timbertrack.inventory.fr31_stock_movements.service;

import java.math.BigDecimal;
import java.util.Set;
import lk.timbertrack.businessrules.br05_no_negative_stock.StockAvailabilityRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentResponse;
import lk.timbertrack.inventory.fr31_stock_movements.domain.StockAdjustment;
import lk.timbertrack.inventory.fr31_stock_movements.repository.StockAdjustmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-31 Stock movements and adjustments: business logic for inventory.stock_adjustments.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class StockAdjustmentService extends CrudService<StockAdjustment, StockAdjustmentRequest, StockAdjustmentResponse> {

    private static final Set<String> FILTERS = Set.of("adjustmentNo", "itemId", "type", "reasonCode", "note", "status", "requestedBy", "approvedBy", "movementId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "adjustmentNo", "itemId", "type", "quantityM3", "reasonCode", "note", "status", "requestedBy", "approvedBy", "approvedAt", "movementId");
    private static final Set<String> SEARCH = Set.of("adjustmentNo", "reasonCode");

    private final ReferenceGenerator references;

    private final StockPosting posting;

    public StockAdjustmentService(StockAdjustmentRepository repository, AuditService audit, ReferenceGenerator references,
            StockPosting posting) {
        super(repository, audit);
        this.references = references;
        this.posting = posting;
    }

    @Override
    protected String auditName() {
        return "inventory.stock_adjustments";
    }

    @Override
    protected StockAdjustment newEntity() {
        return new StockAdjustment();
    }

    @Override
    protected void apply(StockAdjustmentRequest request, StockAdjustment entity) {
        StockAdjustmentMapper.apply(request, entity);
    }

    @Override
    protected StockAdjustmentResponse toResponse(StockAdjustment entity) {
        return StockAdjustmentMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(StockAdjustmentRequest request) {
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
    protected void beforeCreate(StockAdjustment e, StockAdjustmentRequest r) {
        // TODO(FR-31): add business checks for a new row here (see README.md in this folder).
        if (e.getAdjustmentNo() == null) {
            e.setAdjustmentNo(references.next("ADJ"));
        }
        e.setRequestedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(StockAdjustment e, StockAdjustmentRequest r) {
        // TODO(FR-31): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Approve the adjustment. BR-07 maker-checker; BR-05 stock must not go negative; then post an ADJUSTMENT movement and store movement_id (BR-09: adjust, never delete).
     * Status: PENDING_APPROVAL -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    /** Approval is what changes the stock: the signed quantity is posted to the line and the ledger (BR-07, BR-09). */
    @Transactional
    public StockAdjustmentResponse approve(Long id, ActionRequest body) {
        return transition(id, body, "approve", Set.of("PENDING_APPROVAL"), "APPROVED", true, this::post);
    }

    private void post(StockAdjustment e) {
        BigDecimal quantity = e.getQuantityM3();
        if (quantity == null || quantity.signum() == 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The adjustment has no quantity to apply.");
        }
        StockPosting.Line line = posting.lock(e.getItemId());
        if (quantity.signum() < 0) {
            StockAvailabilityRule.check(line.onHand(), line.reserved(), quantity.abs());
        }
        posting.change(line.id(), quantity);
        boolean scrap = e.getType() != null && e.getType().startsWith("DAMAGE");
        e.setMovementId(posting.record(line, scrap ? "SCRAP" : "ADJUST", quantity.signum(), quantity.abs(), e.getNote(),
                e.getAdjustmentNo(), "POSTED"));
    }

    @Transactional
    public StockAdjustmentResponse reject(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-31): add any extra checks this step needs.
        return transition(id, body, "reject", Set.of("PENDING_APPROVAL"), "REJECTED", false, e -> { });
    }

}
