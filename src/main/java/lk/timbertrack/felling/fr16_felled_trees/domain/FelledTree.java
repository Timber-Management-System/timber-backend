package lk.timbertrack.felling.fr16_felled_trees.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table felling.felled_trees (FR-16 Felled trees).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "felled_trees", schema = "felling")
public class FelledTree extends BaseEntity {

    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId; // FK -> felling.work_orders

    @Column(name = "tree_id")
    private Long treeId;

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "felled_on")
    private LocalDate felledOn;

    @Column(name = "stump_diam_cm", precision = 6, scale = 1)
    private BigDecimal stumpDiamCm;

    @Column(name = "total_volume_m3", precision = 12, scale = 3)
    private BigDecimal totalVolumeM3;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "client_uuid")
    private UUID clientUuid;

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

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public LocalDate getFelledOn() {
        return felledOn;
    }

    public void setFelledOn(LocalDate felledOn) {
        this.felledOn = felledOn;
    }

    public BigDecimal getStumpDiamCm() {
        return stumpDiamCm;
    }

    public void setStumpDiamCm(BigDecimal stumpDiamCm) {
        this.stumpDiamCm = stumpDiamCm;
    }

    public BigDecimal getTotalVolumeM3() {
        return totalVolumeM3;
    }

    public void setTotalVolumeM3(BigDecimal totalVolumeM3) {
        this.totalVolumeM3 = totalVolumeM3;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public UUID getClientUuid() {
        return clientUuid;
    }

    public void setClientUuid(UUID clientUuid) {
        this.clientUuid = clientUuid;
    }
}
