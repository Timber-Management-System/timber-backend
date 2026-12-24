package lk.timbertrack.procurement.fr45_goods_received.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrder;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrderLine;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderLineRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.SupplierRepository;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineResponse;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedResponse;
import lk.timbertrack.procurement.fr45_goods_received.domain.GoodsReceived;
import lk.timbertrack.procurement.fr45_goods_received.domain.GoodsReceivedLine;
import lk.timbertrack.procurement.fr45_goods_received.repository.GoodsReceivedLineRepository;
import lk.timbertrack.procurement.fr45_goods_received.repository.GoodsReceivedRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoodsReceivedService extends CrudService<GoodsReceived, GoodsReceivedRequest, GoodsReceivedResponse> {

    private static final Set<String> FILTERS = Set.of(
            "grnNo", "poId", "supplierId", "receivedOn", "receivedBy", "status", "notes");

    private static final Set<String> SORTS = Set.of(
            "id", "createdAt", "updatedAt", "grnNo", "poId", "supplierId",
            "receivedOn", "receivedBy", "status", "notes");

    private static final Set<String> SEARCH = Set.of("grnNo");

    private final ReferenceGenerator references;
    private final GoodsReceivedLineRepository goodsReceivedLineRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderLineRepository purchaseOrderLineRepository;
    private final SupplierRepository supplierRepository;

    public GoodsReceivedService(
            GoodsReceivedRepository repository,
            AuditService audit,
            ReferenceGenerator references,
            GoodsReceivedLineRepository goodsReceivedLineRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            PurchaseOrderLineRepository purchaseOrderLineRepository,
            SupplierRepository supplierRepository) {

        super(repository, audit);
        this.references = references;
        this.goodsReceivedLineRepository = goodsReceivedLineRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderLineRepository = purchaseOrderLineRepository;
        this.supplierRepository = supplierRepository;
    }

    @Override
    protected String auditName() {
        return "procurement.goods_received";
    }

    @Override
    protected GoodsReceived newEntity() {
        return new GoodsReceived();
    }

    @Override
    protected void apply(GoodsReceivedRequest request, GoodsReceived entity) {
        GoodsReceivedMapper.apply(request, entity);
    }

    @Override
    protected GoodsReceivedResponse toResponse(GoodsReceived entity) {
        return GoodsReceivedMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(GoodsReceivedRequest request) {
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
    protected void beforeCreate(GoodsReceived entity, GoodsReceivedRequest request) {
        validateHeader(entity);

        if (entity.getGrnNo() == null) {
            entity.setGrnNo(references.next("GRN"));
        }

        entity.setStatus("DRAFT");
    }

    @Override
    protected void beforeUpdate(GoodsReceived entity, GoodsReceivedRequest request) {
        if (!"DRAFT".equals(entity.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Only DRAFT goods received notes can be updated.");
        }

        if (!goodsReceivedLineRepository.findByGrnIdOrderByIdAsc(entity.getId()).isEmpty()) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Remove or complete the existing GRN workflow before changing its header.");
        }

        validateHeader(entity);
    }

    private void validateHeader(GoodsReceived entity) {
        if (entity.getPoId() == null || entity.getSupplierId() == null
                || entity.getReceivedOn() == null) {
            throw validation("Purchase order, supplier and received date are required.");
        }

        PurchaseOrder order = purchaseOrderRepository.findById(entity.getPoId())
                .orElseThrow(() -> validation("Purchase order was not found."));

        if (!"APPROVED".equals(order.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Goods can only be received against an APPROVED purchase order.");
        }

        if (!entity.getSupplierId().equals(order.getSupplierId())) {
            throw validation("The GRN supplier must match the purchase order supplier.");
        }

        if (!supplierRepository.existsById(entity.getSupplierId())) {
            throw validation("Supplier was not found.");
        }

        if (entity.getReceivedOn().isAfter(LocalDate.now())) {
            throw validation("Received date cannot be in the future.");
        }
    }

    @Transactional
    public GoodsReceivedResponse post(Long id, ActionRequest body) {
        return transition(
                id,
                body,
                "post",
                Set.of("DRAFT"),
                "POSTED",
                false,
                this::postPurchaseOrderQuantities);
    }

    private void postPurchaseOrderQuantities(GoodsReceived grn) {
        List<GoodsReceivedLine> lines =
                goodsReceivedLineRepository.findByGrnIdOrderByIdAsc(grn.getId());

        if (lines.isEmpty()) {
            throw validation("A GRN must contain at least one line before posting.");
        }

        validateHeader(grn);

        Map<Long, BigDecimal> quantitiesByPoLine = new HashMap<>();
        Map<Long, PurchaseOrderLine> lockedLines = new HashMap<>();

        for (GoodsReceivedLine grnLine : lines) {
            if (grnLine.getPoLineId() == null) {
                throw validation("Every GRN line must reference a purchase order line.");
            }

            validateQuantities(
                    grnLine.getQtyReceived(),
                    grnLine.getQtyRejected(),
                    grnLine.getRejectReason());

            PurchaseOrderLine poLine = lockedLines.computeIfAbsent(
                    grnLine.getPoLineId(),
                    lineId -> purchaseOrderLineRepository.findByIdForUpdate(lineId)
                            .orElseThrow(() -> validation("Purchase order line was not found.")));

            if (!grn.getPoId().equals(poLine.getPoId())) {
                throw validation("A GRN line references a line from another purchase order.");
            }

            quantitiesByPoLine.merge(
                    poLine.getId(),
                    grnLine.getQtyReceived(),
                    BigDecimal::add);
        }

        for (Map.Entry<Long, BigDecimal> entry : quantitiesByPoLine.entrySet()) {
            PurchaseOrderLine poLine = lockedLines.get(entry.getKey());

            BigDecimal ordered = zero(poLine.getQuantity());
            BigDecimal alreadyReceived = zero(poLine.getReceivedQty());
            BigDecimal thisGrn = entry.getValue();

            BigDecimal newTotal = alreadyReceived.add(thisGrn);

            if (newTotal.compareTo(ordered) > 0) {
                throw validation(
                        "Cannot post GRN: received quantity would exceed ordered quantity for PO line "
                                + poLine.getId() + ".");
            }

            poLine.setReceivedQty(newTotal);
            purchaseOrderLineRepository.saveAndFlush(poLine);
        }
    }

    @Transactional(readOnly = true)
    public List<GoodsReceivedLineResponse> listLines(Long id) {
        load(id);

        return goodsReceivedLineRepository
                .findByGrnIdOrderByIdAsc(id)
                .stream()
                .map(GoodsReceivedLineMapper::toResponse)
                .toList();
    }

    @Transactional
    public GoodsReceivedLineResponse addGoodsReceivedLine(
            Long id,
            GoodsReceivedLineRequest request) {

        GoodsReceived grn = load(id);

        if (!"DRAFT".equals(grn.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Lines can only be added to a DRAFT GRN.");
        }

        if (request == null || request.poLineId() == null) {
            throw validation("Purchase order line is required.");
        }

        validateQuantities(
                request.qtyReceived(),
                request.qtyRejected(),
                request.rejectReason());

        if (request.movementId() != null) {
            throw validation("Stock movement IDs are system-managed and cannot be supplied.");
        }

        PurchaseOrderLine poLine = purchaseOrderLineRepository
                .findById(request.poLineId())
                .orElseThrow(() -> validation("Purchase order line was not found."));

        if (!grn.getPoId().equals(poLine.getPoId())) {
            throw validation("The selected purchase order line does not belong to this GRN.");
        }

        GoodsReceivedLine child = new GoodsReceivedLine();
        GoodsReceivedLineMapper.apply(request, child);
        child.setGrnId(id);
        child.setMovementId(null);

        child = goodsReceivedLineRepository.saveAndFlush(child);

        GoodsReceivedLineResponse response = GoodsReceivedLineMapper.toResponse(child);
        audit.record("CREATE", "procurement.goods_received_lines",
                child.getId(), null, response);

        return response;
    }

    private void validateQuantities(
            BigDecimal received,
            BigDecimal rejected,
            String rejectReason) {

        if (received == null || rejected == null) {
            throw validation("Received and rejected quantities are required.");
        }

        if (received.signum() < 0 || rejected.signum() < 0) {
            throw validation("Received and rejected quantities cannot be negative.");
        }

        if (received.scale() > 3 || rejected.scale() > 3) {
            throw validation("Quantities cannot have more than three decimal places.");
        }

        if (received.add(rejected).signum() <= 0) {
            throw validation("At least one of received or rejected quantity must be greater than zero.");
        }

        if (rejected.signum() > 0
                && (rejectReason == null || rejectReason.isBlank())) {
            throw validation("A rejection reason is required when rejected quantity is greater than zero.");
        }
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private ApiException validation(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }
}
