package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** The rows of an import file as text, after the columns were matched. dryRun only checks them. */
public record SpeciesImportRequest(@NotEmpty @Size(max = 500) List<@Valid Row> rows, boolean dryRun) {

    /** row is the line number in the file, for the error list. */
    public record Row(int row, @Size(max = 200) String code, @Size(max = 200) String nameEn,
            @Size(max = 400) String scientificName, @Size(max = 40) String protectedText, @Size(max = 200) String tradeGroup,
            @Size(max = 40) String density) {
    }
}
