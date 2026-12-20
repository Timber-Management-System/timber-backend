package lk.timbertrack.sales.fr43_export_sales.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The export sale form. draft = true saves a DRAFT; false submits it for document clearance (PENDING_DOCS), which needs
 * the destination, currency, a total value of at least 1 and an ETD that is not in the past.
 */
public record ExportSaleInput(
        @NotNull LocalDate orderDate,
        LocalDate etd,
        @NotBlank @Size(max = 100) String customerName,
        @Size(max = 100) String destinationCountry,
        @Size(max = 64) String incoterm,
        @Size(max = 64) String container,
        @Size(max = 100) String speciesGrade,
        @Pattern(regexp = "USD|EUR|GBP|AUD|LKR", message = "must be one of USD, EUR, GBP, AUD, LKR") String currency,
        @DecimalMin("0.01") @DecimalMax("10000") @Digits(integer = 5, fraction = 2) BigDecimal volumeM3,
        @DecimalMin("1") @DecimalMax("100000000") @Digits(integer = 9, fraction = 2) BigDecimal totalValue,
        @Size(max = 500) String note,
        boolean draft) {
}
