package lk.timbertrack.felling.fr17_log_tags.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.logs.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, log_no, audit columns) are not accepted here.
 */
public record TimberLogRequest(
        @NotNull(groups = OnCreate.class) Long felledTreeId,
        Long speciesId,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal lengthM,
        @Digits(integer = 5, fraction = 1) @PositiveOrZero BigDecimal smallEndCm,
        @Digits(integer = 5, fraction = 1) @PositiveOrZero BigDecimal largeEndCm,
        @Digits(integer = 5, fraction = 1) @PositiveOrZero BigDecimal midGirthCm,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3,
        @Size(max = 64) String grade,
        @Size(max = 64) String qrCode,
        @NotNull(groups = OnUpdate.class) Long version) {
}
