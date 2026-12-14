package lk.timbertrack.site.fr10_site_lot.domain;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Table site.sites (FR-10 Site and lot).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "sites", schema = "site")
public class Site extends BaseEntity implements HasStatus {

    @Column(name = "site_code", nullable = false)
    private String siteCode;

    @Column(name = "name")
    private String name;

    @Column(name = "district")
    private String district;

    @Column(name = "gn_division")
    private String gnDivision;

    @Column(name = "ownership")
    private String ownership;

    @Column(name = "area_ha", precision = 10, scale = 2)
    private BigDecimal areaHa;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "boundary")
    private JsonNode boundary;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "status", nullable = false)
    private String status = "SURVEY_PENDING";

    public String getSiteCode() {
        return siteCode;
    }

    public void setSiteCode(String siteCode) {
        this.siteCode = siteCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getGnDivision() {
        return gnDivision;
    }

    public void setGnDivision(String gnDivision) {
        this.gnDivision = gnDivision;
    }

    public String getOwnership() {
        return ownership;
    }

    public void setOwnership(String ownership) {
        this.ownership = ownership;
    }

    public BigDecimal getAreaHa() {
        return areaHa;
    }

    public void setAreaHa(BigDecimal areaHa) {
        this.areaHa = areaHa;
    }

    public JsonNode getBoundary() {
        return boundary;
    }

    public void setBoundary(JsonNode boundary) {
        this.boundary = boundary;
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

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }
}
