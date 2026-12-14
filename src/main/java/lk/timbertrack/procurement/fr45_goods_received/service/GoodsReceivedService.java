package lk.timbertrack.procurement.fr45_goods_received.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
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

    public GoodsReceivedService(GoodsReceivedRepository repository, AuditService audit, ReferenceGenerator references, GoodsReceivedLineRepository goodsReceivedLineRepository) {
        super(repository, audit);
        this.references = references;
        this.goodsReceivedLineRepository = goodsReceivedLineRepository;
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
    }

    @Override
    protected void beforeUpdate(GoodsReceived e, GoodsReceivedRequest r) {
        // TODO(FR-45): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Post the GRN: update purchase_order_lines.received_qty and post an IN stock movement per line (FR-31).
     * Status: DRAFT -> POSTED.
     */
    @Transactional
    public GoodsReceivedResponse post(Long id, ActionRequest body) {
        // TODO(FR-45): add any extra checks this step needs.
        return transition(id, body, "post", Set.of("DRAFT"), "POSTED", false, e -> { });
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
        load(id);
        // TODO(FR-45): check the parent's status allows new lines and apply any business rule.
        GoodsReceivedLine child = new GoodsReceivedLine();
        GoodsReceivedLineMapper.apply(request, child);
        child.setGrnId(id);
        child = goodsReceivedLineRepository.saveAndFlush(child);
        GoodsReceivedLineResponse out = GoodsReceivedLineMapper.toResponse(child);
        audit.record("CREATE", "procurement.goods_received_lines", child.getId(), null, out);
        return out;
    }
}
