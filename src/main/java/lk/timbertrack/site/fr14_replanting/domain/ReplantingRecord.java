package lk.timbertrack.site.fr14_replanting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table site.replanting_records (FR-14 Replanting).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "replanting_records", schema = "site")
public class ReplantingRecord extends BaseEntity {

    @Column(name = "site_id")
    private Long siteId; // FK -> site.sites

    @Column(name = "lot_id")
    private Long lotId; // FK -> site.lots

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "seedlings")
    private Integer seedlings;

    @Column(name = "planted_on")
    private LocalDate plantedOn;

    @Column(name = "survival_pct", precision = 5, scale = 2)
    private BigDecimal survivalPct;

    @Column(name = "checked_on")
    private LocalDate checkedOn;

    @Column(name = "notes")
    private String notes;

    public Long getSiteId() {
        return siteId;
    }

    public void setSiteId(Long siteId) {
        this.siteId = siteId;
    }

    public Long getLotId() {
        return lotId;
    }

    public void setLotId(Long lotId) {
        this.lotId = lotId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public Integer getSeedlings() {
        return seedlings;
    }

    public void setSeedlings(Integer seedlings) {
        this.seedlings = seedlings;
    }

    public LocalDate getPlantedOn() {
        return plantedOn;
    }

    public void setPlantedOn(LocalDate plantedOn) {
        this.plantedOn = plantedOn;
    }

    public BigDecimal getSurvivalPct() {
        return survivalPct;
    }

    public void setSurvivalPct(BigDecimal survivalPct) {
        this.survivalPct = survivalPct;
    }

    public LocalDate getCheckedOn() {
        return checkedOn;
    }

    public void setCheckedOn(LocalDate checkedOn) {
        this.checkedOn = checkedOn;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
