package lk.timbertrack.felling.fr15_work_orders.api.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one felling.work_order_equipment row under its parent. The parent id comes from the URL.
 */
public record WorkOrderEquipmentRequest(
        @Size(max = 255) String equipment,
        @PositiveOrZero Integer quantity) {
}
