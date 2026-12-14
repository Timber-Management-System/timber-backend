package lk.timbertrack.licence.fr06_quota_tracking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table licence.felling_entries (FR-06 Quota tracking).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "felling_entries", schema = "licence")
public class FellingEntry extends BaseEntity {

    @Column(name = "permit_id")
    private Long permitId; // FK -> licence.felling_permits

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "felled_tree_id")
    private Long felledTreeId;

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "felled_on")
    private LocalDate felledOn;

    public Long getPermitId() {
        return permitId;
    }

    public void setPermitId(Long permitId) {
        this.permitId = permitId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public Long getFelledTreeId() {
        return felledTreeId;
    }

    public void setFelledTreeId(Long felledTreeId) {
        this.felledTreeId = felledTreeId;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public void setVolumeM3(BigDecimal volumeM3) {
        this.volumeM3 = volumeM3;
    }

    public LocalDate getFelledOn() {
        return felledOn;
    }

    public void setFelledOn(LocalDate felledOn) {
        this.felledOn = felledOn;
    }
}
