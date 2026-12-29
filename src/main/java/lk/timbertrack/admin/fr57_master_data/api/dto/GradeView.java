package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.math.BigDecimal;

/** One grade (S-12.7). {@code priceFactor} comes from the approved grade rules; null for rejects and log grades. */
public record GradeView(long id, String code, String name, String appliesTo, String description, BigDecimal priceFactor,
        boolean active, long version) {
}
