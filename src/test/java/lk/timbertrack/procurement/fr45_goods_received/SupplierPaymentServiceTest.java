package lk.timbertrack.procurement.fr45_goods_received;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrder;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.SupplierRepository;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentResponse;
import lk.timbertrack.procurement.fr45_goods_received.domain.SupplierPayment;
import lk.timbertrack.procurement.fr45_goods_received.repository.SupplierPaymentRepository;
import lk.timbertrack.procurement.fr45_goods_received.service.SupplierPaymentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SupplierPaymentServiceTest {

    private SupplierPaymentRepository repository;
    private AuditService audit;
    private ReferenceGenerator references;
    private SupplierRepository suppliers;
    private PurchaseOrderRepository purchaseOrders;
    private SupplierPaymentService service;

    @BeforeEach
    void setUp() {
        repository = mock(SupplierPaymentRepository.class);
        audit = mock(AuditService.class);
        references = mock(ReferenceGenerator.class);
        suppliers = mock(SupplierRepository.class);
        purchaseOrders = mock(PurchaseOrderRepository.class);

        when(repository.saveAndFlush(any(SupplierPayment.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(references.next("SPAY")).thenReturn("SPAY-2026-000001");

        service = new SupplierPaymentService(
                repository, audit, references, suppliers, purchaseOrders);
    }

    @Test
    void createGeneratesReferenceAndStoresValidPayment() {
        when(suppliers.existsById(1L)).thenReturn(true);

        SupplierPaymentResponse created = service.create(request(
                1L, null, "BANK_TRANSFER", "PAID", 0L));

        assertThat(created.paymentRef()).isEqualTo("SPAY-2026-000001");
        assertThat(created.supplierId()).isEqualTo(1L);
        assertThat(created.amountLkr()).isEqualByComparingTo("15000.00");
        assertThat(created.status()).isEqualTo("PAID");
    }

    @Test
    void createRejectsUnknownSupplier() {
        when(suppliers.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.create(
                request(1L, null, "CASH", "PAID", 0L)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void createRejectsInvalidPaymentMethod() {
        when(suppliers.existsById(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                request(1L, null, "CARD", "PAID", 0L)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void createRejectsInvalidPaymentStatus() {
        when(suppliers.existsById(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                request(1L, null, "CASH", "CANCELLED", 0L)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void createRejectsPurchaseOrderBelongingToAnotherSupplier() {
        PurchaseOrder po = new PurchaseOrder();
        ReflectionTestUtils.setField(po, "supplierId", 2L);

        when(suppliers.existsById(1L)).thenReturn(true);
        when(purchaseOrders.findById(10L)).thenReturn(Optional.of(po));

        assertThatThrownBy(() -> service.create(
                request(1L, 10L, "BANK_TRANSFER", "PAID", 0L)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    private static SupplierPaymentRequest request(
            Long supplierId, Long poId, String method, String status, Long version) {
        return new SupplierPaymentRequest(
                supplierId,
                poId,
                LocalDate.of(2026, 12, 18),
                new BigDecimal("15000.00"),
                method,
                status,
                "TXN-001",
                "Test supplier payment",
                version);
    }
}
