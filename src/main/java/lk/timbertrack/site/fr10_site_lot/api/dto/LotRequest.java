package lk.timbertrack.site.fr10_site_lot.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one site.lots row under its parent. The parent id comes from the URL.
 */
public record LotRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String lotNo,
        @Digits(integer = 8, fraction = 2) @PositiveOrZero BigDecimal areaHa) {
}
