package lk.timbertrack.felling.fr15_work_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table felling.work_order_trees (FR-15 Work orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "work_order_trees", schema = "felling")
public class WorkOrderTree extends BaseEntity implements HasStatus {

    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId; // FK -> felling.work_orders

    @Column(name = "tree_id")
    private Long treeId; // FK -> site.trees

    @Column(name = "status")
    private String status;

    public Long getWorkOrderId() {
        return workOrderId;
    }

    public void setWorkOrderId(Long workOrderId) {
        this.workOrderId = workOrderId;
    }

    public Long getTreeId() {
        return treeId;
    }

    public void setTreeId(Long treeId) {
        this.treeId = treeId;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }
}
