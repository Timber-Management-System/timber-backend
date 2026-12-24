package lk.timbertrack.procurement.fr44_suppliers_purchase_orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.Supplier;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.SupplierRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service.SupplierService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SupplierServiceTest {

    private SupplierRepository repository;
    private AuditService audit;
    private SupplierService service;

    @BeforeEach
    void setUp() {
        repository = mock(SupplierRepository.class);
        audit = mock(AuditService.class);

        when(repository.saveAndFlush(any(Supplier.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service = new SupplierService(repository, audit);
    }

    @Test
    void createTrimsSupplierCodeAndDefaultsStatusToPending() {
        when(repository.existsBySupplierCode("SUP-001")).thenReturn(false);

        SupplierResponse created = service.create(request(" SUP-001 ", null));

        assertThat(created.supplierCode()).isEqualTo("SUP-001");
        assertThat(created.status()).isEqualTo("PENDING");
        assertThat(created.blockReason()).isNull();
    }

    @Test
    void createRejectsDuplicateSupplierCode() {
        when(repository.existsBySupplierCode("SUP-001")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("SUP-001", null)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.DATA_CONFLICT);
    }

    @Test
    void createRejectsBlankSupplierCode() {
        assertThatThrownBy(() -> service.create(request("   ", null)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void updateRejectsSupplierThatIsNotPending() {
        Supplier approved = supplier(10L, "APPROVED");
        when(repository.findById(10L)).thenReturn(Optional.of(approved));

        assertThatThrownBy(() -> service.update(10L, request(null, 0L)))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.INVALID_STATUS);
    }

    @Test
    void approveChangesPendingSupplierToApproved() {
        Supplier pending = supplier(10L, "PENDING");
        when(repository.findById(10L)).thenReturn(Optional.of(pending));

        SupplierResponse approved = service.approve(10L, new ActionRequest(0L, null));

        assertThat(approved.status()).isEqualTo("APPROVED");
        assertThat(approved.blockReason()).isNull();
    }

    @Test
    void blockRequiresReasonAndStoresIt() {
        assertThatThrownBy(() -> service.block(10L, new ActionRequest(0L, "   ")))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        Supplier pending = supplier(10L, "PENDING");
        when(repository.findById(10L)).thenReturn(Optional.of(pending));

        SupplierResponse blocked = service.block(
                10L, new ActionRequest(0L, "Documents need verification"));

        assertThat(blocked.status()).isEqualTo("BLOCKED");
        assertThat(blocked.blockReason()).isEqualTo("Documents need verification");
    }

    private static SupplierRequest request(String code, Long version) {
        return new SupplierRequest(
                code, "Test Supplier", "TIMBER", "Test Contact",
                "0771234567", "supplier@example.com", "Colombo",
                null, 30, (short) 4, null, version);
    }

    private static Supplier supplier(Long id, String status) {
        Supplier supplier = new Supplier();
        ReflectionTestUtils.setField(supplier, "id", id);
        ReflectionTestUtils.setField(supplier, "version", 0L);
        supplier.setSupplierCode("SUP-001");
        supplier.setName("Test Supplier");
        supplier.setStatus(status);
        return supplier;
    }
}