package lk.timbertrack.licence.fr08_transport_permit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table licence.transport_permit_logs (FR-08 Transport permit).
 * Columns match the Flyway migrations in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "transport_permit_logs", schema = "licence")
public class TransportPermitLog extends BaseEntity {

    @Column(name = "transport_permit_id", nullable = false)
    private Long transportPermitId; // FK -> licence.transport_permits

    @Column(name = "log_id")
    private Long logId; // FK -> felling.logs

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "active", nullable = false)
    private Boolean active = true;

    public Long getTransportPermitId() {
        return transportPermitId;
    }

    public void setTransportPermitId(Long transportPermitId) {
        this.transportPermitId = transportPermitId;
    }

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public void setVolumeM3(BigDecimal volumeM3) {
        this.volumeM3 = volumeM3;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
