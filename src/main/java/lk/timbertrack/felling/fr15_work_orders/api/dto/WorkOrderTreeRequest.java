package lk.timbertrack.felling.fr15_work_orders.api.dto;

import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one felling.work_order_trees row under its parent. The parent id comes from the URL.
 */
public record WorkOrderTreeRequest(
        Long treeId) {
}
