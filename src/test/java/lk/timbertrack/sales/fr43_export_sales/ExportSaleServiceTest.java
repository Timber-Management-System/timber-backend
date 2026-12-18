package lk.timbertrack.sales.fr43_export_sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br12_export_documents.ExportDocumentsRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentResponse;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleResponse;
import lk.timbertrack.sales.fr43_export_sales.domain.ExportDocument;
import lk.timbertrack.sales.fr43_export_sales.domain.ExportSale;
import lk.timbertrack.sales.fr43_export_sales.repository.ExportDocumentRepository;
import lk.timbertrack.sales.fr43_export_sales.repository.ExportSaleRepository;
import lk.timbertrack.sales.fr43_export_sales.service.ExportSaleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ExportSaleServiceTest {

    private ExportSaleRepository saleRepository;
    private ExportDocumentRepository docRepository;
    private AuditService auditService;
    private ReferenceGenerator referenceGenerator;
    private ExportSaleService service;

    @BeforeEach
    void setUp() {
        saleRepository = mock(ExportSaleRepository.class);
        docRepository = mock(ExportDocumentRepository.class);
        auditService = mock(AuditService.class);
        referenceGenerator = mock(ReferenceGenerator.class);

        when(referenceGenerator.next("EXP")).thenReturn("EXP-2026-000001");
        when(saleRepository.saveAndFlush(any(ExportSale.class))).thenAnswer(inv -> inv.getArgument(0));
        when(docRepository.saveAndFlush(any(ExportDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        service = new ExportSaleService(saleRepository, auditService, referenceGenerator, docRepository);
    }

    @Test
    void createGeneratesReferenceDefaultsDocStatusAndNormalizesCurrency() {
        ExportSaleRequest request = new ExportSaleRequest(
            null, 1L, "Germany", "FOB Colombo", " eur ",
            new BigDecimal("45000.00"), "MSCU-1234567", CompanyClock.today().plusDays(14), null, null);

        ExportSaleResponse created = service.create(request);

        assertThat(created.reference()).isEqualTo("EXP-2026-000001");
        assertThat(created.status()).isEqualTo("DRAFT");
        assertThat(created.docStatus()).isEqualTo("MISSING");
        assertThat(created.currency()).isEqualTo("EUR");
    }

    @Test
    void createRejectsUnsupportedCurrencyDocStatusSmallTotalOrPastEtd() {
        ExportSaleRequest badCurrency = new ExportSaleRequest(
            null, 1L, "Japan", "CIF", "JPY", new BigDecimal("1000.00"), null, null, null, null);
        assertThatThrownBy(() -> service.create(badCurrency))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportSaleRequest badDocStatus = new ExportSaleRequest(
            null, 1L, "Germany", "FOB", "USD", new BigDecimal("1000.00"), null, null, "READY", null);
        assertThatThrownBy(() -> service.create(badDocStatus))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportSaleRequest zeroValue = new ExportSaleRequest(
            null, 1L, "Germany", "FOB", "USD", BigDecimal.ZERO, null, null, null, null);
        assertThatThrownBy(() -> service.create(zeroValue))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportSaleRequest pastEtd = new ExportSaleRequest(
            null, 1L, "Germany", "FOB", "USD", new BigDecimal("1000.00"), null,
            CompanyClock.today().minusDays(1), null, null);
        assertThatThrownBy(() -> service.create(pastEtd))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void updateBlocksNonEditableStatusesAndAllowsPartialUpdateWithoutTouchingPastEtd() {
        ExportSale locked = sale(10L, "DOCS_READY", CompanyClock.today().plusDays(5));
        when(saleRepository.findById(10L)).thenReturn(Optional.of(locked));

        ExportSaleRequest editLocked = new ExportSaleRequest(
            null, null, "Sweden", null, null, null, null, null, null, 0L);
        assertThatThrownBy(() -> service.update(10L, editLocked))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.INVALID_STATUS);

        ExportSale draftWithOlderEtd = sale(11L, "DRAFT", CompanyClock.today().minusDays(3));
        when(saleRepository.findById(11L)).thenReturn(Optional.of(draftWithOlderEtd));

        ExportSaleRequest partialWithoutEtd = new ExportSaleRequest(
            null, null, "United Kingdom", null, "gbp", null, "CONT-2", null, null, 0L);
        ExportSaleResponse updated = service.update(11L, partialWithoutEtd);

        assertThat(updated.destination()).isEqualTo("United Kingdom");
        assertThat(updated.currency()).isEqualTo("GBP");
        assertThat(updated.containerNo()).isEqualTo("CONT-2");
    }

    @Test
    void addExportDocumentValidatesParentStatusDefaultsAndDefectNote() {
        ExportSale locked = sale(10L, "DISPATCHED", CompanyClock.today().plusDays(5));
        when(saleRepository.findById(10L)).thenReturn(Optional.of(locked));

        ExportDocumentRequest validDoc = new ExportDocumentRequest(
            " export_permit ", "EP-001", "Forest Dept", null, null, null, null, null);
        assertThatThrownBy(() -> service.addExportDocument(10L, validDoc))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.INVALID_STATUS);

        ExportSale pending = sale(11L, "PENDING_DOCS", CompanyClock.today().plusDays(5));
        when(saleRepository.findById(11L)).thenReturn(Optional.of(pending));

        ExportDocumentResponse added = service.addExportDocument(11L, validDoc);
        assertThat(added.exportSaleId()).isEqualTo(11L);
        assertThat(added.docType()).isEqualTo("EXPORT_PERMIT");
        assertThat(added.required()).isTrue();
        assertThat(added.verification()).isEqualTo("UNVERIFIED");

        ExportDocumentRequest blankType = new ExportDocumentRequest(
            "   ", "EP-002", "Forest Dept", null, true, "VERIFIED", null, null);
        assertThatThrownBy(() -> service.addExportDocument(11L, blankType))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportDocumentRequest badVerification = new ExportDocumentRequest(
            "EXPORT_PERMIT", "EP-003", "Forest Dept", null, true, "APPROVED", null, null);
        assertThatThrownBy(() -> service.addExportDocument(11L, badVerification))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportDocumentRequest defectiveNoNote = new ExportDocumentRequest(
            "EXPORT_PERMIT", "EP-004", "Forest Dept", null, true, "DEFECTIVE", "   ", null);
        assertThatThrownBy(() -> service.addExportDocument(11L, defectiveNoNote))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void submitDocsRequiresCoreFieldsAndSetsDocStatusFromAttachedRows() {
        ExportSale incomplete = sale(10L, "DRAFT", null);
        when(saleRepository.findById(10L)).thenReturn(Optional.of(incomplete));

        assertThatThrownBy(() -> service.submitDocs(10L, new ActionRequest(0L, null)))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportSale readyNoDocs = sale(11L, "DRAFT", CompanyClock.today().plusDays(7));
        when(saleRepository.findById(11L)).thenReturn(Optional.of(readyNoDocs));
        when(docRepository.findByExportSaleIdOrderByIdAsc(11L)).thenReturn(List.of());

        ExportSaleResponse submittedEmpty = service.submitDocs(11L, new ActionRequest(0L, null));
        assertThat(submittedEmpty.status()).isEqualTo("PENDING_DOCS");
        assertThat(submittedEmpty.docStatus()).isEqualTo("MISSING");

        ExportSale revisionWithDocs = sale(12L, "REVISION_REQUIRED", CompanyClock.today().plusDays(7));
        when(saleRepository.findById(12L)).thenReturn(Optional.of(revisionWithDocs));
        when(docRepository.findByExportSaleIdOrderByIdAsc(12L))
            .thenReturn(List.of(document(12L, "EXPORT_PERMIT", "UNVERIFIED")));

        ExportSaleResponse resubmitted = service.submitDocs(12L, new ActionRequest(0L, null));
        assertThat(resubmitted.status()).isEqualTo("PENDING_DOCS");
        assertThat(resubmitted.docStatus()).isEqualTo("PENDING");
    }

    @Test
    void docsReadyEnforcesBr12AndSetsDocStatusApproved() {
        ExportSale pending = sale(10L, "PENDING_DOCS", CompanyClock.today().plusDays(10));
        when(saleRepository.findById(10L)).thenReturn(Optional.of(pending));
        when(docRepository.findByExportSaleIdOrderByIdAsc(10L)).thenReturn(List.of(
            document(10L, "EXPORT_PERMIT", "VERIFIED"),
            document(10L, "COMMERCIAL_INVOICE", "UNVERIFIED")));

        assertThatThrownBy(() -> service.docsReady(10L, new ActionRequest(0L, null)))
            .isInstanceOf(BusinessRuleViolation.class)
            .extracting("code")
            .isEqualTo(BusinessRuleCode.EXPORT_DOCS_INCOMPLETE);

        when(docRepository.findByExportSaleIdOrderByIdAsc(10L)).thenReturn(allVerifiedDocs(10L));

        ExportSaleResponse ready = service.docsReady(10L, new ActionRequest(0L, "All verified"));
        assertThat(ready.status()).isEqualTo("DOCS_READY");
        assertThat(ready.docStatus()).isEqualTo("APPROVED");
    }

    @Test
    void requestRevisionRequiresReasonAndClearsApprovedDocStatus() {
        assertThatThrownBy(() -> service.requestRevision(10L, new ActionRequest(0L, "   ")))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportSale pending = sale(10L, "PENDING_DOCS", CompanyClock.today().plusDays(10));
        pending.setDocStatus("APPROVED");
        when(saleRepository.findById(10L)).thenReturn(Optional.of(pending));

        ExportSaleResponse revised = service.requestRevision(10L, new ActionRequest(0L, "Fix invoice total"));
        assertThat(revised.status()).isEqualTo("REVISION_REQUIRED");
        assertThat(revised.docStatus()).isEqualTo("PENDING");
    }

    @Test
    void dispatchEnforcesBr12AgainBeforeShipping() {
        ExportSale docsReady = sale(10L, "DOCS_READY", CompanyClock.today().plusDays(10));
        when(saleRepository.findById(10L)).thenReturn(Optional.of(docsReady));
        when(docRepository.findByExportSaleIdOrderByIdAsc(10L)).thenReturn(List.of(
            document(10L, "EXPORT_PERMIT", "VERIFIED"),
            document(10L, "COMMERCIAL_INVOICE", "VERIFIED"),
            document(10L, "PACKING_LIST", "VERIFIED"),
            document(10L, "PHYTOSANITARY", "DEFECTIVE")));

        assertThatThrownBy(() -> service.dispatch(10L, new ActionRequest(0L, null)))
            .isInstanceOf(BusinessRuleViolation.class)
            .extracting("code")
            .isEqualTo(BusinessRuleCode.EXPORT_DOCS_INCOMPLETE);

        when(docRepository.findByExportSaleIdOrderByIdAsc(10L)).thenReturn(allVerifiedDocs(10L));

        ExportSaleResponse dispatched = service.dispatch(10L, new ActionRequest(0L, null));
        assertThat(dispatched.status()).isEqualTo("DISPATCHED");
        assertThat(dispatched.docStatus()).isEqualTo("APPROVED");
    }

    @Test
    void cancelRequiresReasonAndBlocksDocsReadyStatus() {
        assertThatThrownBy(() -> service.cancel(10L, new ActionRequest(0L, "")))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        ExportSale docsReady = sale(10L, "DOCS_READY", CompanyClock.today().plusDays(10));
        when(saleRepository.findById(10L)).thenReturn(Optional.of(docsReady));
        assertThatThrownBy(() -> service.cancel(10L, new ActionRequest(0L, "Buyer cancelled")))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.INVALID_STATUS);

        ExportSale draft = sale(11L, "DRAFT", CompanyClock.today().plusDays(10));
        when(saleRepository.findById(11L)).thenReturn(Optional.of(draft));

        ExportSaleResponse cancelled = service.cancel(11L, new ActionRequest(0L, "Buyer withdrew order"));
        assertThat(cancelled.status()).isEqualTo("CANCELLED");
    }

    private static ExportSale sale(Long id, String status, LocalDate etd) {
        ExportSale sale = new ExportSale();
        ReflectionTestUtils.setField(sale, "id", id);
        ReflectionTestUtils.setField(sale, "version", 0L);
        sale.setReference("EXP-2026-000010");
        sale.setCustomerId(1L);
        sale.setDestination("Germany");
        sale.setIncoterm("FOB Colombo");
        sale.setCurrency("USD");
        sale.setTotalValue(new BigDecimal("50000.00"));
        sale.setContainerNo("MSCU-1234567");
        sale.setEtd(etd);
        sale.setStatus(status);
        sale.setDocStatus("MISSING");
        return sale;
    }

    private static ExportDocument document(Long saleId, String docType, String verification) {
        ExportDocument doc = new ExportDocument();
        doc.setExportSaleId(saleId);
        doc.setDocType(docType);
        doc.setRequired(Boolean.TRUE);
        doc.setVerification(verification);
        return doc;
    }

    private static List<ExportDocument> allVerifiedDocs(Long saleId) {
        return ExportDocumentsRule.REQUIRED.stream()
            .map(type -> document(saleId, type, "VERIFIED"))
            .toList();
    }
}
