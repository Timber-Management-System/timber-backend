package lk.timbertrack.admin.fr57_master_data.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of admin.species.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record SpeciesRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String code,
        @Size(max = 255) String commonName,
        @Size(max = 255) String scientificName,
        @Size(max = 255) String localName,
        @Digits(integer = 6, fraction = 2) @PositiveOrZero BigDecimal densityKgM3,
        JsonNode gradeRules,
        Boolean active,
        @NotNull(groups = OnUpdate.class) Long version) {
}
