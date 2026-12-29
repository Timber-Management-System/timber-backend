package lk.timbertrack.finance.fr49_profitability.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * The profitability screen (the frontend's ProfitabilityData): one profit line per invoice line, the cost rates used and
 * the margin target and floor. The frontend groups the lines by site, product or customer and by period.
 */
public record ProfitabilityData(List<Line> lines, List<Rate> rates, Settings settings) {

    /**
     * One issued invoice line. revenue: before VAT, less its share of approved credit notes. cost: m³ x cost per m³ for
     * each part (TIMBER, FELLING, TRANSPORT, SAWMILL, OVERHEAD).
     */
    public record Line(String invoiceId, String invoiceNumber, LocalDate issueDate, String customerCode, String customerName,
            String species, String grade, String product, String site, BigDecimal m3, BigDecimal revenue, BigDecimal cost,
            Map<String, BigDecimal> costParts) {
    }

    /** Approved cost per m³ by part. site and species are "*": the rates are company-wide for now. */
    public record Rate(String site, String species, Map<String, BigDecimal> parts) {
    }

    /**
     * targetPct: the margin aimed for; floorPct: below this a line is red. speciesTargets: species that have their own
     * target (S-28.7). warnWithinPts: how far under the target still counts as nearly there.
     */
    public record Settings(BigDecimal targetPct, BigDecimal floorPct, BigDecimal warnWithinPts,
            Map<String, BigDecimal> speciesTargets) {
    }
}
