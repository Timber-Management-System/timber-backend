package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.businessrules.br10_entry_deadline.EntryDeadlineRule;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService.WorkOrderRef;
import org.springframework.stereotype.Component;

/** Checks shared by the FR-18 labour, equipment and safety services. */
@Component
public class FieldRecordChecks {

    /** Work order statuses that still take labour and equipment records. */
    static final Set<String> OPEN_WORK_ORDER = Set.of("PLANNED", "IN_PROGRESS");

    static final BigDecimal HOURS_PER_DAY = new BigDecimal("24");

    private final WorkOrderService workOrders;
    private final SettingsService settings;

    public FieldRecordChecks(WorkOrderService workOrders, SettingsService settings) {
        this.workOrders = workOrders;
        this.settings = settings;
    }

    /** 422 UNKNOWN_WORK_ORDER when the id does not exist. */
    WorkOrderRef requireWorkOrder(Long workOrderId) {
        return workOrders.ref(workOrderId).orElseThrow(() -> new ApiException(EquipmentSafetyErrorCode.UNKNOWN_WORK_ORDER,
                "Work order " + workOrderId + " does not exist", Map.of("field", "workOrderId")));
    }

    /** The work order exists and is PLANNED or IN_PROGRESS, else 409 WORK_ORDER_CLOSED. */
    void requireOpenWorkOrder(Long workOrderId) {
        WorkOrderRef ref = requireWorkOrder(workOrderId);
        if (!OPEN_WORK_ORDER.contains(ref.status())) {
            throw new ApiException(EquipmentSafetyErrorCode.WORK_ORDER_CLOSED, "Work order " + ref.workOrderId() + " is "
                    + ref.status().toLowerCase(Locale.ROOT) + ": its labour and equipment records can't be added or changed",
                    Map.of("field", "workOrderId"));
        }
    }

    /** BR-10: field data is entered within the configured number of days and not in the future. */
    void requireWithinEntryDeadline(LocalDate date) {
        EntryDeadlineRule.check(date, CompanyClock.today(), settings.entryDeadlineDays());
    }

    /** At most 24 hours in one day, counting the extra hours (overtime) when given. */
    static void requireHoursInDay(BigDecimal hours, BigDecimal extraHours, String field) {
        BigDecimal total = (hours == null ? BigDecimal.ZERO : hours).add(extraHours == null ? BigDecimal.ZERO : extraHours);
        if (total.compareTo(HOURS_PER_DAY) > 0) {
            throw new ApiException(EquipmentSafetyErrorCode.INVALID_INPUT, "More than 24 hours in one day (" + total.stripTrailingZeros()
                    .toPlainString() + ")", Map.of("field", field));
        }
    }
}
