package lk.timbertrack.site.fr13_protected_species.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table site.protected_species (FR-13 Protected species).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "protected_species", schema = "site")
public class ProtectedSpecies extends BaseEntity {

    @Column(name = "species_id")
    private Long speciesId;

    @Column(name = "legal_ref")
    private String legalRef;

    @Column(name = "category")
    private String category;

    @Column(name = "rule")
    private String rule;

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public String getLegalRef() {
        return legalRef;
    }

    public void setLegalRef(String legalRef) {
        this.legalRef = legalRef;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getRule() {
        return rule;
    }

    public void setRule(String rule) {
        this.rule = rule;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
