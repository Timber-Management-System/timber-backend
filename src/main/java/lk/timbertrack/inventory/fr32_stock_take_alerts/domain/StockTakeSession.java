package lk.timbertrack.inventory.fr32_stock_take_alerts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table inventory.stock_take_sessions (FR-32 Stock take and alerts).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "stock_take_sessions", schema = "inventory")
public class StockTakeSession extends BaseEntity implements HasStatus {

    @Column(name = "session_no", nullable = false)
    private String sessionNo;

    @Column(name = "location_id")
    private Long locationId; // FK -> inventory.locations

    @Column(name = "count_date")
    private LocalDate countDate;

    @Column(name = "status", nullable = false)
    private String status = "OPEN";

    @Column(name = "started_by")
    private Long startedBy;

    public String getSessionNo() {
        return sessionNo;
    }

    public void setSessionNo(String sessionNo) {
        this.sessionNo = sessionNo;
    }

    public Long getLocationId() {
        return locationId;
    }

    public void setLocationId(Long locationId) {
        this.locationId = locationId;
    }

    public LocalDate getCountDate() {
        return countDate;
    }

    public void setCountDate(LocalDate countDate) {
        this.countDate = countDate;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public Long getStartedBy() {
        return startedBy;
    }

    public void setStartedBy(Long startedBy) {
        this.startedBy = startedBy;
    }
}
