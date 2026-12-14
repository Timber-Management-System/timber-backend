package lk.timbertrack.site.fr10_site_lot.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of site.sites.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record SiteRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String siteCode,
        @Size(max = 255) String name,
        @Size(max = 255) String district,
        @Size(max = 255) String gnDivision,
        @Size(max = 255) String ownership,
        @Digits(integer = 8, fraction = 2) @PositiveOrZero BigDecimal areaHa,
        JsonNode boundary,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        @NotNull(groups = OnUpdate.class) Long version) {
}
