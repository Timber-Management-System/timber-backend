package lk.timbertrack.felling.fr15_work_orders.api.dto;

import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one felling.work_order_events row under its parent. The parent id comes from the URL.
 */
public record WorkOrderEventRequest(
        @Size(max = 64) String event,
        @Size(max = 4000) String note) {
}
