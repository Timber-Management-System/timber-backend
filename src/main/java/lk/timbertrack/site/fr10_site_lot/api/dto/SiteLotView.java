package lk.timbertrack.site.fr10_site_lot.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One lot of a site, as the S-03.1 register shows it.
 * status: ACTIVE (trees surveyed, workable), SURVEY_PENDING (no trees yet), QUOTA_USED (the linked permit's
 * volume quota is used up) or CLOSED. {@code permit} is the lot's current felling permit number.
 */
public record SiteLotView(
        String id,
        String siteId,
        String siteCode,
        String siteName,
        String lotNumber,
        String district,
        String gnDivision,
        String owner,
        String ownershipType,
        BigDecimal area,
        String permit,
        String accessNotes,
        BigDecimal latitude,
        BigDecimal longitude,
        String status,
        int treeCount,
        String closedReason,
        Instant updatedAt,
        long version) {
}
