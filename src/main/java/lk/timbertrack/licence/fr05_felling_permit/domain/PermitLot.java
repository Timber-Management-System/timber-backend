package lk.timbertrack.licence.fr05_felling_permit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table licence.permit_lots (FR-05 Felling permit).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "permit_lots", schema = "licence")
public class PermitLot extends BaseEntity {

    @Column(name = "permit_id", nullable = false)
    private Long permitId; // FK -> licence.felling_permits

    @Column(name = "lot_id")
    private Long lotId; // FK -> site.lots

    @Column(name = "area_ha", precision = 10, scale = 2)
    private BigDecimal areaHa;

    public Long getPermitId() {
        return permitId;
    }

    public void setPermitId(Long permitId) {
        this.permitId = permitId;
    }

    public Long getLotId() {
        return lotId;
    }

    public void setLotId(Long lotId) {
        this.lotId = lotId;
    }

    public BigDecimal getAreaHa() {
        return areaHa;
    }

    public void setAreaHa(BigDecimal areaHa) {
        this.areaHa = areaHa;
    }
}
