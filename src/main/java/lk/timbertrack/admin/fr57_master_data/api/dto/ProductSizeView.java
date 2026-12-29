package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.math.BigDecimal;

/** One standard size (S-22.5). volumeM3 is per piece, worked out from the dimensions. */
public record ProductSizeView(long id, String code, String product, String category, Long speciesId, String species,
        Integer thicknessMm, Integer widthMm, Integer lengthMm, BigDecimal volumeM3, String unitCode, String unitSymbol,
        boolean active, long version) {
}
