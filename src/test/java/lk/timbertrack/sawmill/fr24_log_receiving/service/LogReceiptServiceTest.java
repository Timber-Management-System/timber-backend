package lk.timbertrack.sawmill.fr24_log_receiving.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService.CurrentVolumeSettings;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator.Formula;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeResponse;
import lk.timbertrack.felling.fr16_felled_trees.service.FelledTreeService;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogResponse;
import lk.timbertrack.felling.fr17_log_tags.service.TimberLogService;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationResponse;
import lk.timbertrack.inventory.fr30_stock_by_location.service.LocationService;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceipt;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceiptLine;
import lk.timbertrack.sawmill.fr24_log_receiving.repository.LogReceiptLineRepository;
import lk.timbertrack.sawmill.fr24_log_receiving.repository.LogReceiptRepository;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripResponse;
import lk.timbertrack.transport.fr20_trips.service.TripService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

class LogReceiptServiceTest {

    private LogReceiptRepository receipts;
    private LogReceiptLineRepository lines;
    private ReferenceGenerator references;
    private TripService trips;
    private TimberLogService timberLogs;
    private FelledTreeService felledTrees;
    private WorkOrderService workOrders;
    private LocationService locations;
    private VolumeSettingService settings;
    private LogReceiptService service;

    @BeforeEach
    void setUp() {
        receipts = mock(LogReceiptRepository.class);
        lines = mock(LogReceiptLineRepository.class);
        references = mock(ReferenceGenerator.class);
        trips = mock(TripService.class);
        timberLogs = mock(TimberLogService.class);
        felledTrees = mock(FelledTreeService.class);
        workOrders = mock(WorkOrderService.class);
        locations = mock(LocationService.class);
        settings = mock(VolumeSettingService.class);

        service = new LogReceiptService(receipts, mock(AuditService.class), references, lines,
                trips, timberLogs, felledTrees, workOrders, locations, settings);
    }

    @Test
    void createsPendingReceiptWithServerManagedTotals() {
        arrivedManifest();
        activeYard();
        when(references.next("LR")).thenReturn("LR-2026-000001");
        when(receipts.saveAndFlush(any(LogReceipt.class))).thenAnswer(call -> call.getArgument(0));

        try (MockedStatic<CurrentUser> currentUser = mockStatic(CurrentUser.class)) {
            currentUser.when(CurrentUser::requireId).thenReturn(90L);
            var result = service.create(new LogReceiptRequest(20L, 30L, null));
            assertEquals("PENDING", result.status());
            assertEquals(1, result.logsExpected());
            assertEquals(0, result.totalLogs());
            assertEquals(new BigDecimal("0.000"), result.totalM3());
            assertEquals(90L, result.receivedBy());
        }
    }

    @Test
    void rejectsDuplicateReceipt() {
        when(receipts.existsByTripId(20L)).thenReturn(true);
        assertThrows(ApiException.class, () -> service.create(new LogReceiptRequest(20L, 30L, null)));
        verify(receipts, never()).saveAndFlush(any(LogReceipt.class));
    }

    @Test
    void rejectsInactiveYard() {
        arrivedManifest();
        when(locations.get(30L)).thenReturn(location(false));
        assertThrows(ApiException.class, () -> service.create(new LogReceiptRequest(20L, 30L, null)));
        verify(receipts, never()).saveAndFlush(any(LogReceipt.class));
    }

    @Test
    void rejectsTripBeforeArrival() {
        when(trips.get(20L)).thenReturn(trip("IN_TRANSIT"));
        assertThrows(ApiException.class, () -> service.create(new LogReceiptRequest(20L, 30L, null)));
        verify(receipts, never()).saveAndFlush(any(LogReceipt.class));
    }

    @Test
    void rejectsLogFromAnotherTrip() {
        openReceipt();
        arrivedManifest();
        activeYard();

        assertThrows(ApiException.class, () -> service.addLogReceiptLine(1L, request(999L)));
        verify(lines, never()).saveAndFlush(any(LogReceiptLine.class));
    }

    @Test
    void rejectsAnAlreadyReceivedLine() {
        openReceipt();
        arrivedManifest();
        activeYard();
        when(lines.existsByLogIdAndVoidedFalse(10L)).thenReturn(true);

        assertThrows(ApiException.class, () -> service.addLogReceiptLine(1L, request(10L)));
        verify(lines, never()).saveAndFlush(any(LogReceiptLine.class));
    }

    @Test
    void rejectsMissingPermitLink() {
        openReceipt();
        arrivedManifest();
        activeYard();
        when(timberLogs.get(10L)).thenReturn(log());
        when(felledTrees.get(40L)).thenReturn(tree());
        when(workOrders.ref(50L)).thenReturn(Optional.empty());

        assertThrows(BusinessRuleViolation.class, () -> service.addLogReceiptLine(1L, request(10L)));
        verify(lines, never()).saveAndFlush(any(LogReceiptLine.class));
    }

    @Test
    void addsVerifiedLineAndUpdatesTotals() {
        LogReceipt receipt = openReceipt();
        arrivedManifest();
        activeYard();
        tracedLog();

        List<LogReceiptLine> stored = new ArrayList<>();
        when(lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(1L)).thenAnswer(call -> List.copyOf(stored));
        when(lines.saveAndFlush(any(LogReceiptLine.class))).thenAnswer(call -> {
            LogReceiptLine line = call.getArgument(0);
            stored.add(line);
            return line;
        });
        when(receipts.saveAndFlush(receipt)).thenReturn(receipt);

        LogReceiptLineResponse result = service.addLogReceiptLine(1L, request(10L));

        assertEquals(10L, result.logId());
        assertEquals(new BigDecimal("0.408"), result.volumeM3());
        assertEquals(1, receipt.getTotalLogs());
        assertEquals(new BigDecimal("0.408"), receipt.getTotalM3());
        assertEquals("IN_PROGRESS", receipt.getStatus());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "Wrong log selected", " Wrong log selected "})
    void removalVoidsInsteadOfDeletingAndRecalculatesTotals(String reason) {
        LogReceipt receipt = openReceipt();
        receipt.setStatus("IN_PROGRESS");

        arrivedManifest();
        LogReceiptLine line = spy(new LogReceiptLine());
        doReturn(0L).when(line).getVersion();
        line.setReceiptId(1L);
        line.setLogId(10L);
        line.setVolumeM3(new BigDecimal("0.408"));

        when(lines.findByIdAndReceiptId(2L, 1L)).thenReturn(Optional.of(line));
        when(lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(1L)).thenAnswer(
                call -> line.isVoided() ? List.of() : List.of(line));
        when(lines.saveAndFlush(line)).thenReturn(line);
        when(receipts.saveAndFlush(receipt)).thenReturn(receipt);

        ActionRequest body = mock(ActionRequest.class);
        when(body.version()).thenReturn(0L);
        when(body.reason()).thenReturn(reason);

        LogReceiptLineResponse result = service.voidLine(1L, 2L, body);
        assertTrue(result.voided());
        assertEquals(reason == null || reason.isBlank() ? null : reason.strip(), result.voidReason());
        assertEquals(0, receipt.getTotalLogs());
        assertEquals("PENDING", receipt.getStatus());
        assertEquals(new BigDecimal("0.000"), receipt.getTotalM3());
    }

    @Test
    void completedReceiptCannotBeChanged() {
        LogReceipt receipt = openReceipt();
        receipt.setStatus("COMPLETED");
        assertThrows(ApiException.class, () -> service.addLogReceiptLine(1L, request(10L)));
        assertThrows(ApiException.class, () -> service.update(1L, new LogReceiptRequest(null, 30L, 0L)));
        verify(lines, never()).saveAndFlush(any(LogReceiptLine.class));
    }

    @Test
    void cannotConfirmUntilAllExpectedLogsAreVerified() {
        LogReceipt receipt = openReceipt();
        arrivedManifest();
        activeYard();
        when(lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(1L)).thenReturn(List.of());

        ApiException ex = assertThrows(ApiException.class, () -> service.confirm(1L, new ActionRequest(0L, null)));
        assertEquals(PlatformErrorCode.VALIDATION_FAILED, ex.getCode());
        assertEquals("PENDING", receipt.getStatus());
        verify(receipts, never()).saveAndFlush(any(LogReceipt.class));
    }

    @Test
    void cannotConfirmUnresolvedDiscrepancy() {
        openReceipt();
        activeYard();
        when(trips.get(20L)).thenReturn(trip("DISCREPANCY"));

        assertThrows(ApiException.class, () -> service.confirm(1L, new ActionRequest(0L, null)));
        verify(receipts, never()).saveAndFlush(any(LogReceipt.class));
    }

    @Test
    void cannotConfirmIfMeasurementsChangedAfterVerification() {
        LogReceipt receipt = openReceipt();
        arrivedManifest();
        activeYard();
        tracedLog();
        LogReceiptLine line = verifiedLine();
        line.setVolumeM3(new BigDecimal("0.100"));
        when(lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(1L)).thenReturn(List.of(line));

        ApiException ex = assertThrows(ApiException.class, () -> service.confirm(1L, new ActionRequest(0L, null)));
        assertEquals(PlatformErrorCode.DATA_CONFLICT, ex.getCode());
        assertEquals("PENDING", receipt.getStatus());
        verify(receipts, never()).saveAndFlush(any(LogReceipt.class));
    }

    @Test
    void confirmsPhysicalReceiptAndExposesLockedVerifiedLines() {
        LogReceipt receipt = openReceipt();
        arrivedManifest();
        activeYard();
        tracedLog();
        when(lines.findByReceiptIdAndVoidedFalseOrderByIdAsc(1L)).thenReturn(List.of(verifiedLine()));
        when(receipts.findById(1L)).thenReturn(Optional.of(receipt));
        when(receipts.saveAndFlush(receipt)).thenReturn(receipt);

        try (MockedStatic<CurrentUser> currentUser = mockStatic(CurrentUser.class)) {
            currentUser.when(CurrentUser::requireId).thenReturn(90L);
            var result = service.confirm(1L, new ActionRequest(0L, null));
            assertEquals("CONFIRMED", result.status());
            assertEquals(1, result.totalLogs());
            assertEquals(1, result.logsExpected());
            assertEquals(new BigDecimal("0.408"), result.totalM3());
            assertEquals(90L, result.receivedBy());
            assertTrue(result.receivedAt() != null);
            var handoff = service.confirmedReceipt(1L);
            assertEquals("CONFIRMED", handoff.receipt().status());
            assertEquals(10L, handoff.lines().get(0).logId());
            assertThrows(ApiException.class, () -> service.confirm(1L, new ActionRequest(0L, null)));
            assertThrows(ApiException.class, () -> service.addLogReceiptLine(1L, request(10L)));
        }
    }

    private LogReceiptLine verifiedLine() {
        LogReceiptLine line = new LogReceiptLine();
        line.setReceiptId(1L);
        line.setLogId(10L);
        line.setLengthM(new BigDecimal("2.00"));
        line.setVolumeM3(new BigDecimal("0.408"));
        line.setGrade("A");
        return line;
    }

    private LogReceipt openReceipt() {
        LogReceipt receipt = spy(new LogReceipt());
        doReturn(1L).when(receipt).getId();
        doReturn(0L).when(receipt).getVersion();
        receipt.setTripId(20L);
        receipt.setYardLocationId(30L);
        receipt.setTotalLogs(0);
        receipt.setTotalM3(new BigDecimal("0.000"));
        when(receipts.findForUpdate(1L)).thenReturn(Optional.of(receipt));
        return receipt;
    }

    private void arrivedManifest() {
        when(trips.get(20L)).thenReturn(trip("DELIVERED"));
        when(trips.listLogs(20L)).thenReturn(List.of(new TripLogResponse(
                100L, 20L, 10L, new BigDecimal("0.408"), false, 0L, null, null, null, null)));
    }

    private TripResponse trip(String status) {
        return new TripResponse(20L, "TRP-20", null, null, null, null, "Yard",
                null, null, null, null, null, status, 0L, null, null, null, null);
    }

    private void activeYard() {
        when(locations.get(30L)).thenReturn(location(true));
    }

    private LocationResponse location(boolean active) {
        return new LocationResponse(30L, "YARD-01", "Log yard", "YARD", null, active, null, 0L, null, null, null, null);
    }

    private void tracedLog() {
        when(timberLogs.get(10L)).thenReturn(log());
        when(felledTrees.get(40L)).thenReturn(tree());
        when(workOrders.ref(50L)).thenReturn(Optional.of(
                new WorkOrderService.WorkOrderRef(50L, "WO-50", 60L, 70L, null, "COMPLETED")));
        when(settings.current()).thenReturn(new CurrentVolumeSettings(Formula.SMALIAN, "UNDER_BARK", "CM", 3, "WASTAGE"));
    }

    private TimberLogResponse log() {
        return new TimberLogResponse(10L, "LOG-10", 40L, 80L, new BigDecimal("2.00"),
                new BigDecimal("40.0"), new BigDecimal("60.0"), null, new BigDecimal("0.408"),
                "A", null, "IN_TRANSIT", 0L, null, null, null, null);
    }

    private FelledTreeResponse tree() {
        return new FelledTreeResponse(40L, 50L, 60L, 80L, null, null, null, null, null, null,
                0L, null, null, null, null);
    }

    private LogReceiptLineRequest request(Long logId) {
        return new LogReceiptLineRequest(logId, null, null, null, null, null);
    }
}
