package lk.timbertrack.admin.fr57_master_data.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

/** The limits of one sawn timber grade (S-22.4). A null limit means "any"; 0 means "none". */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GradeRule(
        @NotBlank String grade,
        @Min(0) @Max(1000) Integer maxKnotsPerM,
        @Min(0) @Max(1000) Integer maxKnotSizeMm,
        @Min(0) @Max(10000) Integer maxSplitMm,
        @Min(0) @Max(100) Integer maxWanePct,
        @NotBlank @Pattern(regexp = "NONE|SURFACE|ANY") String rotInsect,
        @Min(1) @Max(100) Integer maxMoisturePct,
        @DecimalMin("0.01") @DecimalMax("9.99") BigDecimal priceFactor) {
}
