package lk.timbertrack.transport.fr22_reconciliation.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.businessrules.br11_transport_tolerance.TransportToleranceRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogResponse;
import lk.timbertrack.transport.fr20_trips.api.dto.TripResponse;
import lk.timbertrack.transport.fr20_trips.service.TripService;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationResponse;
import lk.timbertrack.transport.fr22_reconciliation.domain.Reconciliation;
import lk.timbertrack.transport.fr22_reconciliation.repository.ReconciliationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-22 Trip reconciliation: business logic for transport.reconciliations.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ReconciliationService extends CrudService<Reconciliation, ReconciliationRequest, ReconciliationResponse> {

    private static final Set<String> FILTERS = Set.of("tripId", "status", "investigationCategory", "reason", "approvedBy");
    private static final Set<String> SORTS = Set.of(
            "id", "createdAt", "updatedAt", "tripId", "expectedM3", "receivedM3",
            "differenceM3", "differencePct", "loadedLogs", "receivedLogs", "missingLogs",
            "investigationCategory", "status", "reason", "approvedBy", "approvedAt");
    private static final Set<String> SEARCH = Set.of("reason", "investigationNote", "investigationCategory");
    private static final Set<String> ALLOWED_TRIP_STATUSES = Set.of("DELIVERED", "DISCREPANCY");
    private static final Set<String> EDITABLE_STATUSES = Set.of("PENDING", "FLAGGED");
    private static final BigDecimal MAX_PERCENT = new BigDecimal("999.99");

    private final TripService tripService;
    private final SettingsService settingsService;

    public ReconciliationService(
            ReconciliationRepository repository,
            AuditService audit,
            TripService tripService,
            SettingsService settingsService) {
        super(repository, audit);
        this.tripService = tripService;
        this.settingsService = settingsService;
    }

    @Override
    protected String auditName() {
        return "transport.reconciliations";
    }

    @Override
    protected Reconciliation newEntity() {
        return new Reconciliation();
    }

    @Override
    protected void apply(ReconciliationRequest request, Reconciliation entity) {
        ReconciliationMapper.apply(request, entity);
    }

    @Override
    protected ReconciliationResponse toResponse(Reconciliation entity) {
        return ReconciliationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ReconciliationRequest request) {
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
    protected void beforeCreate(Reconciliation e, ReconciliationRequest r) {
        TripResponse trip = requireArrivedTrip(e.getTripId());
        if (e.getExpectedM3() == null) {
            if (trip.loadedM3() == null) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                        "expectedM3 is required when the trip has no loadedM3");
            }
            e.setExpectedM3(trip.loadedM3());
        }
        if (e.getReceivedM3() == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "receivedM3 is required");
        }
        resolveAndValidateLogCounts(e, e.getTripId(), true);
        evaluateAndApplyTolerance(e);
    }

    @Override
    protected void beforeUpdate(Reconciliation e, ReconciliationRequest r) {
        if (!EDITABLE_STATUSES.contains(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "Only PENDING or FLAGGED reconciliations can be edited (status is " + e.getStatus() + ")");
        }
        TripResponse trip = requireArrivedTrip(e.getTripId());
        if (e.getExpectedM3() == null) {
            if (trip.loadedM3() == null) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                        "expectedM3 is required when the trip has no loadedM3");
            }
            e.setExpectedM3(trip.loadedM3());
        }
        if (e.getReceivedM3() == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "receivedM3 is required");
        }
        resolveAndValidateLogCounts(e, e.getTripId(), false);
        evaluateAndApplyTolerance(e);
    }

    /**
     * Accept a flagged difference with a reason. BR-07: approver must not be the maker.
     * Status: FLAGGED -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public ReconciliationResponse approve(Long id, ActionRequest body) {
        Reconciliation current = load(id);
        checkVersion(current, body.version());
        if (!"FLAGGED".equals(current.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "Cannot approve when the status is " + current.getStatus() + ". Allowed from: FLAGGED");
        }
        requireReason(body);
        if (current.getExpectedM3() == null || current.getReceivedM3() == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "Expected and received volumes are required before approval");
        }

        Long approverId = CurrentUser.requireId();
        MakerCheckerRule.check(current.getCreatedBy(), approverId);
        TransportToleranceRule.Result result = TransportToleranceRule.evaluate(
                current.getExpectedM3(), current.getReceivedM3(), settingsService.transportTolerancePct());

        return transition(id, body, "approve", Set.of("FLAGGED"), "APPROVED", true, e -> {
            e.setDifferenceM3(result.differenceM3());
            e.setDifferencePct(clampPct(result.differencePct()));
            e.setReason(body.reason().trim());
        });
    }

    private TripResponse requireArrivedTrip(Long tripId) {
        TripResponse trip = tripService.get(tripId);
        if (!ALLOWED_TRIP_STATUSES.contains(trip.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "Trip must have arrived (DELIVERED or DISCREPANCY) before reconciliation (status is " + trip.status() + ")");
        }
        return trip;
    }

    private void resolveAndValidateLogCounts(Reconciliation e, Long tripId, boolean allowTripDefaults) {
        if (allowTripDefaults
                && e.getLoadedLogs() == null
                && e.getReceivedLogs() == null
                && e.getMissingLogs() == null) {
            List<TripLogResponse> logs = tripService.listLogs(tripId);
            if (!logs.isEmpty()) {
                int loaded = logs.size();
                int received = (int) logs.stream().filter(l -> Boolean.TRUE.equals(l.received())).count();
                e.setLoadedLogs(loaded);
                e.setReceivedLogs(received);
                e.setMissingLogs(loaded - received);
            }
            return;
        }
        Integer loaded = e.getLoadedLogs();
        Integer received = e.getReceivedLogs();
        Integer missing = e.getMissingLogs();
        if (loaded != null && received != null) {
            if (received > loaded) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "receivedLogs cannot exceed loadedLogs");
            }
            int computedMissing = loaded - received;
            if (missing == null) {
                e.setMissingLogs(computedMissing);
            } else if (!missing.equals(computedMissing)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                        "missingLogs must equal loadedLogs - receivedLogs");
            }
        } else if (loaded != null && missing != null && missing > loaded) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "missingLogs cannot exceed loadedLogs");
        }
    }

    private TransportToleranceRule.Result evaluateAndApplyTolerance(Reconciliation e) {
        BigDecimal expected = e.getExpectedM3().setScale(3, RoundingMode.HALF_UP);
        BigDecimal received = e.getReceivedM3().setScale(3, RoundingMode.HALF_UP);
        e.setExpectedM3(expected);
        e.setReceivedM3(received);

        BigDecimal tolerancePct = settingsService.transportTolerancePct();
        TransportToleranceRule.Result result = TransportToleranceRule.evaluate(expected, received, tolerancePct);
        e.setDifferenceM3(result.differenceM3());
        e.setDifferencePct(clampPct(result.differencePct()));
        e.setStatus(result.status());
        return result;
    }

    private static BigDecimal clampPct(BigDecimal pct) {
        return pct.compareTo(MAX_PERCENT) > 0 ? MAX_PERCENT : pct;
    }
}
