package lk.timbertrack.felling.fr15_work_orders.api.dto;

import jakarta.validation.constraints.Size;

/** Start or complete (note optional) or cancel (note is the reason, 10+ characters). */
public record WorkOrderNoteRequest(@Size(max = 1000) String note) {
}
