package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one licence.permit_lots row under its parent. The parent id comes from the URL.
 */
public record PermitLotRequest(
        Long lotId,
        @Digits(integer = 8, fraction = 2) @PositiveOrZero BigDecimal areaHa) {
}
