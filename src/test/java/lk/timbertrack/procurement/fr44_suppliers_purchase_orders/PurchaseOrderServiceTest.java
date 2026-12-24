package lk.timbertrack.procurement.fr44_suppliers_purchase_orders;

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
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrder;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrderLine;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderLineRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service.PurchaseOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PurchaseOrderServiceTest {

    private PurchaseOrderRepository repository;
    private PurchaseOrderLineRepository lineRepository;
    private AuditService audit;
    private ReferenceGenerator references;
    private PurchaseOrderService service;

    @BeforeEach
    void setUp() {
        repository = mock(PurchaseOrderRepository.class);
        lineRepository = mock(PurchaseOrderLineRepository.class);
        audit = mock(AuditService.class);
        references = mock(ReferenceGenerator.class);

        when(references.next("PO")).thenReturn("PO-2026-000001");
        when(repository.saveAndFlush(any(PurchaseOrder.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service = new PurchaseOrderService(repository, audit, references, lineRepository);
    }

    @Test
    void createGeneratesPurchaseOrderNumberAndDefaultsToDraft() {
        PurchaseOrderResponse created = service.create(request(
                LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 12, 28),
                null));

        assertThat(created.poNo()).isEqualTo("PO-2026-000001");
        assertThat(created.status()).isEqualTo("DRAFT");
        assertThat(created.supplierId()).isEqualTo(1L);
    }

    @Test
    void createRejectsExpectedDateBeforeOrderDate() {
        assertThatThrownBy(() -> service.create(request(
                LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 19),
                null)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void submitRequiresAtLeastOnePurchaseOrderLine() {
        when(lineRepository.findByPoIdOrderByIdAsc(10L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.submit(10L, new ActionRequest(0L, null)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void submitChangesDraftToPendingWhenOrderHasLines() {
        PurchaseOrder draft = purchaseOrder(10L, "DRAFT");
        PurchaseOrderLine line = new PurchaseOrderLine();
        line.setPoId(10L);

        when(lineRepository.findByPoIdOrderByIdAsc(10L)).thenReturn(List.of(line));
        when(repository.findById(10L)).thenReturn(Optional.of(draft));

        PurchaseOrderResponse submitted = service.submit(10L, new ActionRequest(0L, null));

        assertThat(submitted.status()).isEqualTo("PENDING");
    }

    @Test
    void cancelRequiresReason() {
        assertThatThrownBy(() -> service.cancel(10L, new ActionRequest(0L, "  ")))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void cancelChangesDraftToCancelled() {
        PurchaseOrder draft = purchaseOrder(10L, "DRAFT");
        when(repository.findById(10L)).thenReturn(Optional.of(draft));

        PurchaseOrderResponse cancelled = service.cancel(
                10L, new ActionRequest(0L, "Order no longer required"));

        assertThat(cancelled.status()).isEqualTo("CANCELLED");
    }

    @Test
    void updateRejectsPurchaseOrderThatIsNotDraft() {
        PurchaseOrder pending = purchaseOrder(10L, "PENDING");
        when(repository.findById(10L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.update(10L, request(null, null, 0L)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.INVALID_STATUS);
    }

    private static PurchaseOrderRequest request(
            LocalDate orderDate, LocalDate expectedDate, Long version) {
        return new PurchaseOrderRequest(
                1L, orderDate, expectedDate, new BigDecimal("25000.00"), version);
    }

    private static PurchaseOrder purchaseOrder(Long id, String status) {
        PurchaseOrder order = new PurchaseOrder();
        ReflectionTestUtils.setField(order, "id", id);
        ReflectionTestUtils.setField(order, "version", 0L);
        order.setPoNo("PO-2026-000010");
        order.setSupplierId(1L);
        order.setOrderDate(LocalDate.of(2026, 12, 18));
        order.setExpectedDate(LocalDate.of(2026, 12, 28));
        order.setTotalLkr(new BigDecimal("25000.00"));
        order.setStatus(status);
        return order;
    }
}