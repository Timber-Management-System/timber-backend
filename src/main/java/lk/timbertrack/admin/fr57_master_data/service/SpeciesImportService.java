package lk.timbertrack.admin.fr57_master_data.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesImportRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesImportResult;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesInput;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-57 species import (S-22.7). Every row is checked first; rows with an error or an existing code or name are left
 * out, so an import never changes a species that is already there.
 */
@Service
public class SpeciesImportService {

    private static final Pattern CODE = Pattern.compile("^[A-Z0-9_-]{2,12}$");
    private static final BigDecimal MAX_DENSITY = BigDecimal.valueOf(2000);

    private final JdbcTemplate jdbc;
    private final SpeciesService species;

    public SpeciesImportService(JdbcTemplate jdbc, SpeciesService species) {
        this.jdbc = jdbc;
        this.species = species;
    }

    @Transactional
    public SpeciesImportResult run(SpeciesImportRequest in) {
        Set<String> codes = new HashSet<>(jdbc.queryForList("SELECT upper(code) FROM admin.species", String.class));
        Set<String> names = new HashSet<>(jdbc.queryForList(
                "SELECT lower(replace(common_name, ' ', '')) FROM admin.species WHERE common_name IS NOT NULL", String.class));
        List<String> grades = jdbc.queryForList("""
                SELECT code FROM admin.grades WHERE active AND applies_to = 'SAWN_TIMBER' AND code <> 'R' ORDER BY sort_order, id
                """, String.class);

        List<SpeciesImportResult.Row> rows = new ArrayList<>();
        List<SpeciesInput> ready = new ArrayList<>();
        int errors = 0;
        int duplicates = 0;
        for (SpeciesImportRequest.Row row : in.rows()) {
            String code = trim(row.code()).toUpperCase(Locale.ROOT);
            String name = trim(row.nameEn());
            String key = name.toLowerCase(Locale.ROOT).replace(" ", "");
            String error = error(row, code, name);
            if (error != null) {
                errors++;
                rows.add(new SpeciesImportResult.Row(row.row(), "FAILED", error));
            } else if (codes.contains(code) || names.contains(key)) {
                duplicates++;
                rows.add(new SpeciesImportResult.Row(row.row(), "DUPLICATE",
                        codes.contains(code) ? "Code " + code + " is already used" : name + " is already in the list"));
            } else {
                // Later rows of the same file must not repeat this one.
                codes.add(code);
                names.add(key);
                rows.add(new SpeciesImportResult.Row(row.row(), "MATCHED", null));
                ready.add(new SpeciesInput(code, blankToNull(row.scientificName()), name, null, null, blankToNull(row.tradeGroup()),
                        density(row), null, grades, "yes".equalsIgnoreCase(trim(row.protectedText())), false, null, null));
            }
        }
        if (!in.dryRun()) {
            ready.forEach(species::create);
        }
        return new SpeciesImportResult(in.rows().size(), ready.size(), errors, duplicates, in.dryRun() ? 0 : ready.size(), rows);
    }

    private static String error(SpeciesImportRequest.Row row, String code, String name) {
        if (code.isEmpty()) {
            return "Code is required";
        }
        if (!CODE.matcher(code).matches()) {
            return "Code must be 2 to 12 letters, digits, - or _";
        }
        if (name.isEmpty() || name.length() > 120) {
            return "Common name is required (120 characters at most)";
        }
        if (trim(row.scientificName()).length() > 200 || trim(row.tradeGroup()).length() > 120) {
            return "Scientific name or trade group is too long";
        }
        String flag = trim(row.protectedText());
        if (!flag.isEmpty() && !"yes".equalsIgnoreCase(flag) && !"no".equalsIgnoreCase(flag)) {
            return "Protected must be Yes or No";
        }
        if (!trim(row.density()).isEmpty()) {
            BigDecimal density = density(row);
            if (density == null || density.signum() <= 0 || density.compareTo(MAX_DENSITY) > 0) {
                return "Density must be a number up to 2000 kg/m³";
            }
        }
        return null;
    }

    private static BigDecimal density(SpeciesImportRequest.Row row) {
        String text = trim(row.density());
        if (text.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    private static String trim(String text) {
        return text == null ? "" : text.trim();
    }

    private static String blankToNull(String text) {
        return trim(text).isEmpty() ? null : text.trim();
    }
}
