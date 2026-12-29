package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Drop-down values for the permit form (frontend PermitFormOptions). Protected species are listed so they can be shown disabled. */
public record PermitFormOptions(
        List<LicenceOption> licences,
        List<String> authorities,
        List<SiteOption> sites,
        List<String> species,
        List<String> protectedSpecies,
        String volumeMethod) {

    public record LicenceOption(String licenceNo, String holder, LocalDate expiresOn) {
    }

    public record SiteOption(String name, List<String> lots) {
    }
}
