package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Record or edit a transport permit (frontend TransportPermitInput + draft). permitId is the permit number from the
 * Forest Department; parentFellingPermit is the felling permit number. A draft needs only those two; sending it checks
 * the rest (BR-04, BR-06). issueImmediately records a permit as ACTIVE straight away and needs the APPROVE permission.
 */
public record TransportPermitInput(
        @NotBlank @Size(max = 40) String permitId,
        @Pattern(regexp = "PER_TRIP|PER_CONSIGNMENT") String scope,
        @Size(max = 60) String tripOrConsignmentRef,
        @Size(max = 60) String deliveryNoteRef,
        @NotBlank @Size(max = 40) String parentFellingPermit,
        @Size(max = 300) String vehicleAndRoute,
        @Size(max = 120) String driverName,
        @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal volumeM3,
        List<@NotBlank @Size(max = 60) String> selectedLogIds,
        @Min(1) @Max(500) Integer scheduledTripsCount,
        LocalDate expiryDate,
        @Size(max = 255) String documentName,
        boolean issueImmediately,
        boolean draft,
        Long version) {

    public List<String> logsOrEmpty() {
        return selectedLogIds == null ? List.of() : selectedLogIds;
    }
}
