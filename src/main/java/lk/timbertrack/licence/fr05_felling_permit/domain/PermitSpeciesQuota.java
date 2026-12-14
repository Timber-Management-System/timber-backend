package lk.timbertrack.licence.fr05_felling_permit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table licence.permit_species_quotas (FR-05 Felling permit).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "permit_species_quotas", schema = "licence")
public class PermitSpeciesQuota extends BaseEntity {

    @Column(name = "permit_id", nullable = false)
    private Long permitId; // FK -> licence.felling_permits

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "quota_trees")
    private Integer quotaTrees;

    @Column(name = "quota_m3", precision = 12, scale = 3)
    private BigDecimal quotaM3;

    @Column(name = "used_trees", nullable = false)
    private Integer usedTrees = 0;

    @Column(name = "used_m3", nullable = false, precision = 12, scale = 3)
    private BigDecimal usedM3 = BigDecimal.ZERO;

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

    public Integer getQuotaTrees() {
        return quotaTrees;
    }

    public void setQuotaTrees(Integer quotaTrees) {
        this.quotaTrees = quotaTrees;
    }

    public BigDecimal getQuotaM3() {
        return quotaM3;
    }

    public void setQuotaM3(BigDecimal quotaM3) {
        this.quotaM3 = quotaM3;
    }

    public Integer getUsedTrees() {
        return usedTrees;
    }

    public void setUsedTrees(Integer usedTrees) {
        this.usedTrees = usedTrees;
    }

    public BigDecimal getUsedM3() {
        return usedM3;
    }

    public void setUsedM3(BigDecimal usedM3) {
        this.usedM3 = usedM3;
    }
}
