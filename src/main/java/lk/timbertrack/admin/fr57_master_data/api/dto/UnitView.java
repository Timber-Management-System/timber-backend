package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.math.BigDecimal;

/** One unit (S-12.8). base is true for m³ and m, which the others are measured in. */
public record UnitView(long id, String code, String name, String symbol, String unitType, String baseSymbol, BigDecimal factor,
        String defaultFor, boolean active, boolean base, long version) {
}
