package lk.timbertrack.procurement.fr45_goods_received;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import lk.timbertrack.core.audit.AuditService;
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
import lk.timbertrack.procurement.fr45_goods_received.service.GoodsReceivedService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class GoodsReceivedServiceTest {

    private GoodsReceivedRepository repository;
    private GoodsReceivedLineRepository lineRepository;
    private PurchaseOrderRepository purchaseOrderRepository;
    private PurchaseOrderLineRepository purchaseOrderLineRepository;
    private SupplierRepository supplierRepository;
    private AuditService audit;
    private ReferenceGenerator references;
    private GoodsReceivedService service;

    @BeforeEach
    void setUp() {
        repository = mock(GoodsReceivedRepository.class);
        lineRepository = mock(GoodsReceivedLineRepository.class);
        purchaseOrderRepository = mock(PurchaseOrderRepository.class);
        purchaseOrderLineRepository = mock(PurchaseOrderLineRepository.class);
        supplierRepository = mock(SupplierRepository.class);
        audit = mock(AuditService.class);
        references = mock(ReferenceGenerator.class);

        when(repository.saveAndFlush(any(GoodsReceived.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(lineRepository.saveAndFlush(any(GoodsReceivedLine.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(purchaseOrderLineRepository.saveAndFlush(any(PurchaseOrderLine.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(references.next("GRN")).thenReturn("GRN-2026-000001");

        when(purchaseOrderRepository.findById(10L))
                .thenReturn(Optional.of(approvedOrder()));

        when(supplierRepository.existsById(1L)).thenReturn(true);

        service = new GoodsReceivedService(
                repository,
                audit,
                references,
                lineRepository,
                purchaseOrderRepository,
                purchaseOrderLineRepository,
                supplierRepository);
    }

    @Test
    void createGeneratesGrnNumber() {
        GoodsReceivedResponse created = service.create(request(0L));

        assertThat(created.grnNo()).isEqualTo("GRN-2026-000001");
        assertThat(created.poId()).isEqualTo(10L);
        assertThat(created.supplierId()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("DRAFT");
    }

    @Test
    void createRejectsPurchaseOrderThatIsNotApproved() {
        PurchaseOrder pendingOrder = approvedOrder();
        pendingOrder.setStatus("PENDING");

        when(purchaseOrderRepository.findById(10L))
                .thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> service.create(request(0L)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.INVALID_STATUS);
    }

    @Test
    void postChangesDraftStatusToPostedAndUpdatesReceivedQuantity() {
        GoodsReceived grn = existingGrn(1L, 0L, "DRAFT");
        PurchaseOrderLine poLine = purchaseOrderLine(20L, "200.000", "0.000");

        when(repository.findById(1L)).thenReturn(Optional.of(grn));
        when(lineRepository.findByGrnIdOrderByIdAsc(1L))
                .thenReturn(List.of(goodsReceivedLine(1L, 20L, "100.000", "5.000")));
        when(purchaseOrderLineRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(poLine));

        GoodsReceivedResponse response = service.post(
                1L, new ActionRequest(0L, null));

        assertThat(response.status()).isEqualTo("POSTED");
        assertThat(poLine.getReceivedQty()).isEqualByComparingTo("100.000");
    }

    @Test
    void postRejectsIncorrectVersion() {
        GoodsReceived grn = existingGrn(1L, 2L, "DRAFT");
        when(repository.findById(1L)).thenReturn(Optional.of(grn));

        assertThatThrownBy(() -> service.post(
                1L, new ActionRequest(1L, null)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VERSION_CONFLICT);
    }

    @Test
    void postRejectsQuantityExceedingPurchaseOrder() {
        GoodsReceived grn = existingGrn(1L, 0L, "DRAFT");
        PurchaseOrderLine poLine = purchaseOrderLine(20L, "100.000", "50.000");

        when(repository.findById(1L)).thenReturn(Optional.of(grn));
        when(lineRepository.findByGrnIdOrderByIdAsc(1L))
                .thenReturn(List.of(goodsReceivedLine(1L, 20L, "60.000", "0.000")));
        when(purchaseOrderLineRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(poLine));

        assertThatThrownBy(() -> service.post(
                1L, new ActionRequest(0L, null)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        assertThat(poLine.getReceivedQty()).isEqualByComparingTo("50.000");
    }

    @Test
    void listLinesReturnsLinesForGrn() {
        GoodsReceived grn = existingGrn(1L, 0L, "DRAFT");
        when(repository.findById(1L)).thenReturn(Optional.of(grn));

        GoodsReceivedLine line = goodsReceivedLine(1L, 20L, "100.000", "5.000");

        when(lineRepository.findByGrnIdOrderByIdAsc(1L))
                .thenReturn(List.of(line));

        List<GoodsReceivedLineResponse> result = service.listLines(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).grnId()).isEqualTo(1L);
        assertThat(result.get(0).poLineId()).isEqualTo(20L);
        assertThat(result.get(0).qtyReceived()).isEqualByComparingTo("100.000");
    }

    @Test
    void addGoodsReceivedLineStoresLineUnderGrn() {
        GoodsReceived grn = existingGrn(1L, 0L, "DRAFT");
        when(repository.findById(1L)).thenReturn(Optional.of(grn));

        when(purchaseOrderLineRepository.findById(20L))
                .thenReturn(Optional.of(purchaseOrderLine(20L, "200.000", "0.000")));

        GoodsReceivedLineResponse response = service.addGoodsReceivedLine(
                1L,
                new GoodsReceivedLineRequest(
                        20L,
                        new BigDecimal("100.000"),
                        new BigDecimal("5.000"),
                        "Damaged items",
                        3L,
                        null));

        assertThat(response.grnId()).isEqualTo(1L);
        assertThat(response.poLineId()).isEqualTo(20L);
        assertThat(response.qtyReceived()).isEqualByComparingTo("100.000");
        assertThat(response.qtyRejected()).isEqualByComparingTo("5.000");
        assertThat(response.rejectReason()).isEqualTo("Damaged items");
    }

    private static GoodsReceivedRequest request(Long version) {
        return new GoodsReceivedRequest(
                10L,
                1L,
                LocalDate.now(),
                5L,
                "Test goods received",
                version);
    }

    private static PurchaseOrder approvedOrder() {
        PurchaseOrder order = new PurchaseOrder();
        order.setSupplierId(1L);
        order.setStatus("APPROVED");
        return order;
    }

    private static PurchaseOrderLine purchaseOrderLine(
            Long id, String quantity, String receivedQuantity) {

        PurchaseOrderLine line = new PurchaseOrderLine();

        ReflectionTestUtils.setField(line, "id", id);
        line.setPoId(10L);
        line.setQuantity(new BigDecimal(quantity));
        line.setReceivedQty(new BigDecimal(receivedQuantity));

        return line;
    }

    private static GoodsReceivedLine goodsReceivedLine(
            Long grnId, Long poLineId, String received, String rejected) {

        GoodsReceivedLine line = new GoodsReceivedLine();
        line.setGrnId(grnId);
        line.setPoLineId(poLineId);
        line.setQtyReceived(new BigDecimal(received));
        line.setQtyRejected(new BigDecimal(rejected));

        if (new BigDecimal(rejected).signum() > 0) {
            line.setRejectReason("Damaged items");
        }

        return line;
    }

    private static GoodsReceived existingGrn(
            Long id, Long version, String status) {

        GoodsReceived grn = new GoodsReceived();

        ReflectionTestUtils.setField(grn, "id", id);
        ReflectionTestUtils.setField(grn, "version", version);

        grn.setGrnNo("GRN-2026-000001");
        grn.setPoId(10L);
        grn.setSupplierId(1L);
        grn.setReceivedOn(LocalDate.now());
        grn.setReceivedBy(5L);
        grn.setStatus(status);

        return grn;
    }
}