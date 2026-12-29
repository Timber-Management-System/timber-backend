package lk.timbertrack.procurement.fr45_goods_received.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineResponse;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedResponse;
import lk.timbertrack.procurement.fr45_goods_received.domain.GoodsReceived;
import lk.timbertrack.procurement.fr45_goods_received.domain.GoodsReceivedLine;
import lk.timbertrack.procurement.fr45_goods_received.repository.GoodsReceivedLineRepository;
import lk.timbertrack.procurement.fr45_goods_received.repository.GoodsReceivedRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-45 Goods received: business logic for procurement.goods_received.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class GoodsReceivedService extends CrudService<GoodsReceived, GoodsReceivedRequest, GoodsReceivedResponse> {

    private static final Set<String> FILTERS = Set.of("grnNo", "poId", "supplierId", "receivedOn", "receivedBy", "status", "notes");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "grnNo", "poId", "supplierId", "receivedOn", "receivedBy", "status", "notes");
    private static final Set<String> SEARCH = Set.of("grnNo");

    private final ReferenceGenerator references;
    private final GoodsReceivedLineRepository goodsReceivedLineRepository;

    private final JdbcTemplate jdbc;

    public GoodsReceivedService(GoodsReceivedRepository repository, AuditService audit, ReferenceGenerator references, GoodsReceivedLineRepository goodsReceivedLineRepository, JdbcTemplate jdbc) {
        super(repository, audit);
        this.references = references;
        this.goodsReceivedLineRepository = goodsReceivedLineRepository;
        this.jdbc = jdbc;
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
    protected void beforeCreate(GoodsReceived e, GoodsReceivedRequest r) {
        // TODO(FR-45): add business checks for a new row here (see README.md in this folder).
        if (e.getGrnNo() == null) {
            e.setGrnNo(references.next("GRN"));
        }
        if (e.getPoId() == null) {
            throw invalid("Choose the purchase order these goods were ordered on.");
        }
        List<Long> supplier = jdbc.queryForList(
                "SELECT supplier_id FROM procurement.purchase_orders WHERE id = ? AND status = 'APPROVED'", Long.class,
                e.getPoId());
        if (supplier.isEmpty()) {
            throw invalid("Goods can only be received on an approved purchase order.");
        }
        e.setSupplierId(supplier.get(0));
        if (e.getReceivedOn() == null) {
            e.setReceivedOn(CompanyClock.today());
        }
        checkReceivedOn(e);
        e.setReceivedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(GoodsReceived e, GoodsReceivedRequest r) {
        if (!"DRAFT".equals(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only draft goods received notes can be updated.");
        }
        checkReceivedOn(e);
    }

    private static void checkReceivedOn(GoodsReceived e) {
        if (e.getReceivedOn() != null && e.getReceivedOn().isAfter(CompanyClock.today())) {
            throw invalid("The received date cannot be in the future.");
        }
    }

    /**
     * Post the GRN: update purchase_order_lines.received_qty and post an IN stock movement per line (FR-31).
     * Status: DRAFT -> POSTED.
     */
    @Transactional
    public GoodsReceivedResponse post(Long id, ActionRequest body) {
        GoodsReceivedResponse posted = transition(id, body, "post", Set.of("DRAFT"), "POSTED", false, e -> { });
        receive(posted);
        return posted;
    }

    private record OrderLine(Long stockItemId, BigDecimal ordered, BigDecimal received) {
    }

    /** Adds each line to the order's received quantity, puts linked items into stock, and completes a full order. */
    private void receive(GoodsReceivedResponse grn) {
        List<GoodsReceivedLine> lines = goodsReceivedLineRepository.findByGrnIdOrderByIdAsc(grn.id());
        if (lines.isEmpty()) {
            throw invalid("Add at least one line before posting.");
        }
        // Lock the order so two receipts cannot both take the same outstanding quantity.
        String status = jdbc.queryForObject("SELECT status FROM procurement.purchase_orders WHERE id = ? FOR UPDATE",
                String.class, grn.poId());
        if (!"APPROVED".equals(status)) {
            throw invalid("The purchase order is no longer approved.");
        }
        Long user = CurrentUser.idOrNull();
        for (GoodsReceivedLine line : lines) {
            BigDecimal quantity = line.getQtyReceived();
            if (quantity == null || quantity.signum() == 0) {
                continue;
            }
            OrderLine ordered = jdbc.query("""
                    SELECT stock_item_id, quantity, received_qty FROM procurement.purchase_order_lines
                     WHERE id = ? AND po_id = ? FOR UPDATE
                    """, (rs, i) -> new OrderLine(rs.getObject("stock_item_id", Long.class), rs.getBigDecimal("quantity"),
                            rs.getBigDecimal("received_qty")), line.getPoLineId(), grn.poId())
                    .stream().findFirst().orElseThrow(() -> invalid("A line does not belong to this purchase order."));
            if (ordered.ordered() != null && ordered.received().add(quantity).compareTo(ordered.ordered()) > 0) {
                throw invalid("More is being received than is still outstanding on the order.");
            }
            jdbc.update("""
                    UPDATE procurement.purchase_order_lines SET received_qty = received_qty + ?, version = version + 1,
                           updated_at = now(), updated_by = ? WHERE id = ?
                    """, quantity, user, line.getPoLineId());
            if (ordered.stockItemId() != null) {
                addStock(grn, line, ordered.stockItemId(), quantity, user);
            }
        }
        jdbc.update("""
                UPDATE procurement.purchase_orders SET status = 'COMPLETED', version = version + 1, updated_at = now(),
                       updated_by = ?
                 WHERE id = ? AND NOT EXISTS (SELECT 1 FROM procurement.purchase_order_lines
                        WHERE po_id = ? AND received_qty < coalesce(quantity, 0))
                """, user, grn.poId(), grn.poId());
    }

    private void addStock(GoodsReceivedResponse grn, GoodsReceivedLine line, long itemId, BigDecimal quantity, Long user) {
        // The line's cost becomes the weighted average of what was there and what was just bought (FR-34).
        jdbc.update("""
                UPDATE inventory.stock_items s
                   SET unit_cost = COALESCE(round((s.on_hand_m3 * COALESCE(s.unit_cost, p.unit_price) + ? * p.unit_price)
                                   / NULLIF(s.on_hand_m3 + ?, 0), 2), s.unit_cost),
                       on_hand_m3 = s.on_hand_m3 + ?, status = 'AVAILABLE', version = s.version + 1,
                       updated_at = now(), updated_by = ?
                  FROM (SELECT (SELECT unit_price FROM procurement.purchase_order_lines WHERE id = ?) AS unit_price) p
                 WHERE s.id = ?
                """, quantity, quantity, quantity, user, line.getPoLineId(), itemId);
        Long movement = jdbc.queryForObject("""
                INSERT INTO inventory.stock_movements (movement_no, item_id, type, to_location_id, quantity_m3, direction,
                       reason, reference_type, reference_id, status, posted_at, posted_by, created_by, updated_by)
                SELECT ?, id, 'RECEIPT', location_id, ?, 1, ?, 'GOODS_RECEIVED', ?, 'POSTED', now(), ?, ?, ?
                  FROM inventory.stock_items WHERE id = ?
                RETURNING id
                """, Long.class, references.next("MV"), quantity, "Received on " + grn.grnNo(), grn.id(), user, user, user,
                itemId);
        line.setMovementId(movement);
    }

    private static ApiException invalid(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }

    /** procurement.goods_received_lines rows under one goods_received row. */
    @Transactional(readOnly = true)
    public List<GoodsReceivedLineResponse> listLines(Long id) {
        load(id);
        return goodsReceivedLineRepository.findByGrnIdOrderByIdAsc(id).stream().map(GoodsReceivedLineMapper::toResponse).toList();
    }

    /** Adds one procurement.goods_received_lines row under a goods_received row. */
    @Transactional
    public GoodsReceivedLineResponse addGoodsReceivedLine(Long id, GoodsReceivedLineRequest request) {
        GoodsReceived parent = load(id);
        if (!"DRAFT".equals(parent.getStatus())) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "Lines cannot be added after the goods are posted.");
        }
        Integer onOrder = jdbc.queryForObject(
                "SELECT count(*) FROM procurement.purchase_order_lines WHERE id = ? AND po_id = ?", Integer.class,
                request.poLineId(), parent.getPoId());
        if (onOrder == null || onOrder == 0) {
            throw invalid("Choose a line of this note's purchase order.");
        }
        if (request.qtyRejected() != null && request.qtyRejected().signum() > 0
                && (request.rejectReason() == null || request.rejectReason().isBlank())) {
            throw invalid("Give the reason for the rejected quantity.");
        }
        GoodsReceivedLine child = new GoodsReceivedLine();
        GoodsReceivedLineMapper.apply(request, child);
        child.setMovementId(null); // set by posting only
        child.setGrnId(id);
        child = goodsReceivedLineRepository.saveAndFlush(child);
        GoodsReceivedLineResponse out = GoodsReceivedLineMapper.toResponse(child);
        audit.record("CREATE", "procurement.goods_received_lines", child.getId(), null, out);
        return out;
    }
}
