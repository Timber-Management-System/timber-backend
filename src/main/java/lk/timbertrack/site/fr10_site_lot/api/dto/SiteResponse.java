package lk.timbertrack.site.fr10_site_lot.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one site.sites row. Secret columns are never included. */
public record SiteResponse(
        Long id,
        String siteCode,
        String name,
        String district,
        String gnDivision,
        String ownership,
        BigDecimal areaHa,
        JsonNode boundary,
        BigDecimal latitude,
        BigDecimal longitude,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
