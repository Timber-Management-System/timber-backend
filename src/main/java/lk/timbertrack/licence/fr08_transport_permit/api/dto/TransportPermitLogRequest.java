package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one licence.transport_permit_logs row under its parent. The parent id comes from the URL.
 */
public record TransportPermitLogRequest(
        Long logId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3) {
}
