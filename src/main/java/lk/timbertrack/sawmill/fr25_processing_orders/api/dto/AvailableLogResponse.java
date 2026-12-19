package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import java.math.BigDecimal;

/** A received log that can currently be selected; this does not reserve it. */
public record AvailableLogResponse(Long logId, String logNo, Long speciesId, Long stockItemId,
        Long stockLocationId, BigDecimal volumeM3) {
}
