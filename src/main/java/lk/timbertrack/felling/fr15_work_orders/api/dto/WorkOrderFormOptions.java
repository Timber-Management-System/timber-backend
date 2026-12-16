package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * S-04.1 drop-downs: open lots with their current permit ({@code ready} = the permit is ACTIVE and not expired, BR-06),
 * active teams, coordinators and equipment.
 */
public record WorkOrderFormOptions(List<Lot> lots, List<TeamView> teams, List<String> coordinators, List<String> equipment) {

    public record Lot(String id, String label, String permitId, String permitStatus, LocalDate permitExpiresOn, boolean ready,
            BigDecimal latitude, BigDecimal longitude) {
    }
}
