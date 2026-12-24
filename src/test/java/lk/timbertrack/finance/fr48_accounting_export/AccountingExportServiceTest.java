package lk.timbertrack.finance.fr48_accounting_export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingInputRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingSnapshotItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingStatusRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ApproveExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportLineItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.RunAccountingExportRequest;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountingConfig;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;
import lk.timbertrack.finance.fr48_accounting_export.repository.AccountMappingRepository;
import lk.timbertrack.finance.fr48_accounting_export.repository.AccountingConfigRepository;
import lk.timbertrack.finance.fr48_accounting_export.repository.ExportRunRepository;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingConfigService;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportExtrasService;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportFileBuilder;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportJson;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportValidator;
import lk.timbertrack.finance.fr48_accounting_export.service.ExportRunService;
import lk.timbertrack.finance.fr48_accounting_export.service.PostedDataQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AccountingExportServiceTest {

    private AccountingConfigRepository configRepository;
    private AccountMappingRepository mappingRepository;
    private ExportRunRepository runRepository;
    private PostedDataQueryService postedDataQueryService;
    private ReferenceGenerator referenceGenerator;
    private AuditService auditService;

    private AccountingConfigService configService;
    private ExportRunService runService;
    private AccountingExportExtrasService extrasService;

    @BeforeEach
    void setUp() {
        configRepository = mock(AccountingConfigRepository.class);
        mappingRepository = mock(AccountMappingRepository.class);
        runRepository = mock(ExportRunRepository.class);
        postedDataQueryService = mock(PostedDataQueryService.class);
        referenceGenerator = mock(ReferenceGenerator.class);
        auditService = mock(AuditService.class);

        when(mappingRepository.saveAndFlush(any(AccountMapping.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runRepository.saveAndFlush(any(ExportRun.class))).thenAnswer(inv -> inv.getArgument(0));
        when(postedDataQueryService.findUserFullNames(any())).thenReturn(Map.of(10L, "Accountant One", 20L, "Owner Two"));

        configService = new AccountingConfigService(configRepository, auditService, mappingRepository, postedDataQueryService);
        runService = new ExportRunService(runRepository, auditService, postedDataQueryService);
        extrasService = new AccountingExportExtrasService(
            configRepository, runRepository, configService, runService,
            postedDataQueryService, referenceGenerator, auditService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validatorRejectsInvalidPeriodsFormulaPrefixesAndAccountCodes() {
        LocalDate start = LocalDate.of(2026, 1, 1);

        assertThatThrownBy(() -> AccountingExportValidator.requirePeriodRange(start, start.minusDays(1)))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> AccountingExportValidator.requirePeriodRange(start, start.plusDays(367)))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> AccountingExportValidator.requireAccountCode("40 10!"))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> AccountingExportValidator.requireSystemItem("=SUM(A1:A2)"))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> AccountingExportValidator.requireAccountName("+Malicious"))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> AccountingExportValidator.requireReason("   \t  "))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void csvBuilderAddsUtf8BomAndNeutralizesFormulaStringsOnly() {
        ExportRun run = new ExportRun();
        run.setReference("ACC-2026-000001");
        run.setAccountingSystem("CSV_FILE");
        run.setExportMode("FILE_EXPORT");
        run.setPeriodStart(LocalDate.of(2026, 11, 1));
        run.setPeriodEnd(LocalDate.of(2026, 11, 30));
        run.setScopes(AccountingExportJson.write(List.of("invoices")));
        run.setMappingSnapshot(AccountingExportJson.write(List.of(
            new AccountMappingSnapshotItem("=SUM(A1:A2)", "5099", "+Formula Name"))));
        run.setExportLines(AccountingExportJson.write(List.of(
            new ExportLineItem(LocalDate.of(2026, 11, 30), "invoices", "=SUM(A1:A2)", "5099", "+Formula Name",
                "LKR", new BigDecimal("185000.5")))));

        AccountingExportFileBuilder.RenderedFile file = AccountingExportFileBuilder.render(run, "csv");
        String csv = new String(file.content(), StandardCharsets.UTF_8);

        assertThat(file.fileName()).isEqualTo("timbertrack-ACC-2026-000001-2026-11.csv");
        assertThat(file.contentType()).isEqualTo(AccountingExportFileBuilder.CSV_CONTENT_TYPE);
        assertThat(csv).startsWith("\uFEFFRunReference,PostingDate,PeriodStart,PeriodEnd,Scope,SystemItem,AccountCode,AccountName,Currency,Amount");
        assertThat(csv).contains("'=SUM(A1:A2),5099,'+Formula Name,LKR,185000.50");
        assertThat(csv).doesNotContain("'185000.50");
    }

    @Test
    void inactiveAccountMappingCannotBeEditedUntilReactivated() {
        AccountMapping inactive = stubMapping(7L, 1L, 2L, false);
        when(mappingRepository.findById(7L)).thenReturn(Optional.of(inactive));

        AccountMappingInputRequest edit = new AccountMappingInputRequest("Timber Sales", "4010", "Sales Revenue", 2L);
        assertThatThrownBy(() -> configService.updateMapping(7L, edit))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.INVALID_STATUS);

        assertThatThrownBy(() -> configService.toggleMappingStatus(7L, new AccountMappingStatusRequest("   ", 2L)))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void runBlockedWhenZeroActiveMappingsExist() {
        AccountingConfig config = stubConfig(1L, true);
        when(configRepository.findById(1L)).thenReturn(Optional.of(config));
        when(mappingRepository.findByConfigIdAndActiveTrueOrderByIdAsc(1L)).thenReturn(List.of());

        RunAccountingExportRequest request = new RunAccountingExportRequest(
            1L, "CSV_FILE", "FILE_EXPORT", List.of("invoices"),
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "MANUAL", null, null);

        assertThatThrownBy(() -> extrasService.run(request))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo(PlatformErrorCode.VALIDATION_FAILED);
    }

    @Test
    void overlappingRunEnforcesBr07MakerCheckerWhileRoutineRunAllowsSelfReconciliation() {
        // 1. Flagged overlap run: maker (user 10) is blocked by BR-07; checker (user 20) succeeds
        ExportRun overlapRun = stubRun(101L, 0L, 10L, "PENDING_APPROVAL", true);
        when(runRepository.findById(101L)).thenReturn(Optional.of(overlapRun));

        signInAs(10L);
        assertThatThrownBy(() -> runService.approveRun(101L, new ApproveExportRunRequest(0L, null, "Self sign-off")))
            .isInstanceOf(BusinessRuleViolation.class)
            .extracting("code")
            .isEqualTo(BusinessRuleCode.SELF_APPROVAL_NOT_ALLOWED);

        signInAs(20L);
        var approved = runService.approveRun(101L, new ApproveExportRunRequest(0L, null, "Verified no duplicates"));
        assertThat(approved.approvalStatus()).isEqualTo("APPROVED");
        assertThat(approved.workflowStatus()).isEqualTo("APPROVED");
        assertThat(approved.approvedById()).isEqualTo("20");
        assertThat(overlapRun.getApprovedBy()).isEqualTo(20L);
        verify(auditService).record(eq("APPROVE"), eq("finance.export_runs"), eq(101L), any(), any());

        // 2. Routine non-overlapping run: maker (user 10) can self-reconcile (approvedBy stays NULL for DB CHECK)
        ExportRun routineRun = stubRun(102L, 0L, 10L, "SUCCESS", false);
        when(runRepository.findById(102L)).thenReturn(Optional.of(routineRun));

        signInAs(10L);
        var reconciled = runService.approveRun(102L, new ApproveExportRunRequest(0L, null, "Reconciled to trial balance"));
        assertThat(reconciled.approvalStatus()).isEqualTo("APPROVED");
        assertThat(reconciled.approvedById()).isEqualTo("10");
        assertThat(routineRun.getApprovedBy()).isNull();
        assertThat(routineRun.getReconciledBy()).isEqualTo(10L);
        verify(auditService).record(eq("RECONCILE"), eq("finance.export_runs"), eq(102L), any(), any());
    }

    private static void signInAs(Long userId) {
        AppUserDetails principal = mock(AppUserDetails.class);
        when(principal.getId()).thenReturn(userId);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    private static AccountingConfig stubConfig(Long id, boolean active) {
        AccountingConfig config = new AccountingConfig() {
            @Override
            public Long getId() {
                return id;
            }
        };
        config.setActive(active);
        return config;
    }

    private static AccountMapping stubMapping(Long id, Long configId, Long version, boolean active) {
        AccountMapping mapping = new AccountMapping() {
            @Override
            public Long getId() {
                return id;
            }

            @Override
            public Long getVersion() {
                return version;
            }
        };
        mapping.setConfigId(configId);
        mapping.setSourceType("Timber Sales");
        mapping.setAccountCode("4010");
        mapping.setDescription("Sales Revenue");
        mapping.setActive(active);
        return mapping;
    }

    private static ExportRun stubRun(Long id, Long version, Long createdBy, String status, boolean overlapFlag) {
        ExportRun run = new ExportRun() {
            @Override
            public Long getId() {
                return id;
            }

            @Override
            public Long getVersion() {
                return version;
            }

            @Override
            public Long getCreatedBy() {
                return createdBy;
            }
        };
        run.setReference("ACC-2026-000" + id);
        run.setStatus(status);
        run.setApprovalStatus("PENDING");
        run.setOverlapFlag(overlapFlag);
        run.setPeriodStart(LocalDate.of(2026, 11, 1));
        run.setPeriodEnd(LocalDate.of(2026, 11, 30));
        run.setScopes(AccountingExportJson.write(List.of("invoices")));
        return run;
    }
}
