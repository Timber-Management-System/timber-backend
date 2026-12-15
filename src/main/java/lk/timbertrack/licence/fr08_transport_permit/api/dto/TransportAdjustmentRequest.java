package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** BR-09 adjustment: a reason of at least 10 characters, and optionally a corrected volume. */
public record TransportAdjustmentRequest(@Size(max = 1000) String reason, @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal volumeM3) {
}
