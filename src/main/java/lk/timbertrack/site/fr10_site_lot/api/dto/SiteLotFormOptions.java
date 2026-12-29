package lk.timbertrack.site.fr10_site_lot.api.dto;

import java.time.LocalDate;
import java.util.List;

/** S-03.2 drop-downs: the 25 districts and the felling permits a lot can be linked to (DRAFT, PENDING, ACTIVE). */
public record SiteLotFormOptions(List<String> districts, List<PermitOption> permits) {

    /** {@code site} is null when the permit has no site yet (it takes the site of the first lot linked). */
    public record PermitOption(String permitNo, String site, String status, LocalDate validUntil) {
    }
}
