package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

/** A report the browser built and downloaded ("Export now"), so the delivery log can show who took it. */
public record DownloadInput(
        @NotBlank String reportId,
        @NotBlank @Pattern(regexp = "PDF|CSV", message = "must be PDF or CSV") String format,
        @PositiveOrZero int rows,
        @PositiveOrZero int sizeBytes) {
}
