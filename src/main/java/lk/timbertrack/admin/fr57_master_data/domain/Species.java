package lk.timbertrack.admin.fr57_master_data.domain;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Table admin.species (FR-57 Master data).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "species", schema = "admin")
public class Species extends BaseEntity {

    @Column(name = "code", nullable = false)
    private String code;

    @Column(name = "common_name")
    private String commonName;

    @Column(name = "scientific_name")
    private String scientificName;

    @Column(name = "local_name")
    private String localName;

    @Column(name = "density_kg_m3", precision = 8, scale = 2)
    private BigDecimal densityKgM3;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "grade_rules")
    private JsonNode gradeRules;

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getCommonName() {
        return commonName;
    }

    public void setCommonName(String commonName) {
        this.commonName = commonName;
    }

    public String getScientificName() {
        return scientificName;
    }

    public void setScientificName(String scientificName) {
        this.scientificName = scientificName;
    }

    public String getLocalName() {
        return localName;
    }

    public void setLocalName(String localName) {
        this.localName = localName;
    }

    public BigDecimal getDensityKgM3() {
        return densityKgM3;
    }

    public void setDensityKgM3(BigDecimal densityKgM3) {
        this.densityKgM3 = densityKgM3;
    }

    public JsonNode getGradeRules() {
        return gradeRules;
    }

    public void setGradeRules(JsonNode gradeRules) {
        this.gradeRules = gradeRules;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
