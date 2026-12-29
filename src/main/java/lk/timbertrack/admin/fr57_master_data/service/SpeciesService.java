package lk.timbertrack.admin.fr57_master_data.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesSummaryResponse;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesView;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-57 species master data. Species are addressed by their code (never reused, FR-57.1) and are deactivated,
 * never deleted (BR-09). Other modules read species through {@link #byId}, {@link #find} and {@link #activeRefs}.
 */
@Service
public class SpeciesService {

    /** A species as other modules need it: for names, BR-02 and validation. */
    public record SpeciesRef(Long id, String code, String name, boolean protectedSpecies, boolean specialPermit, boolean active) {
    }

    private static final String COLUMNS = """
            SELECT s.id, s.code, s.scientific_name, s.common_name, s.name_si, s.name_ta, s.trade_group, s.density_kg_m3,
                   s.yield_target_pct, s.allowed_grades::text AS allowed_grades, s.is_protected, s.special_permit,
                   s.legal_reference, s.active, s.deactivation_reason, s.updated_at, s.version,
                   (SELECT count(DISTINCT q.permit_id) FROM licence.permit_species_quotas q WHERE q.species_id = s.id) AS u_permits,
                   (SELECT count(*) FROM site.trees t WHERE t.species_id = s.id) AS u_trees,
                   (SELECT count(*) FROM felling.logs l WHERE l.species_id = s.id
                       AND l.status IN ('ACTIVE', 'IN_TRANSIT', 'RECEIVED')) AS u_logs,
                   (SELECT count(*) FROM inventory.stock_items i WHERE i.species_id = s.id AND i.on_hand_m3 > 0) AS u_stock,
                   (SELECT count(*) FROM sales.price_lists p WHERE p.species_id = s.id AND p.status <> 'RETIRED') AS u_prices
              FROM admin.species s
            """;

    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {
    };

    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final AuditService audit;

    public SpeciesService(NamedParameterJdbcTemplate jdbc, ObjectMapper objectMapper, AuditService audit) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.audit = audit;
    }

    /** Filters: q (code, names, scientific name), status = all|active|inactive, protection = all|protected|other. */
    @Transactional(readOnly = true)
    public PageResponse<SpeciesView> list(PageQuery page, String status, String protection) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>();
        if ("active".equalsIgnoreCase(status)) {
            where.add("s.active");
        } else if ("inactive".equalsIgnoreCase(status)) {
            where.add("NOT s.active");
        }
        if ("protected".equalsIgnoreCase(protection)) {
            where.add("s.is_protected");
        } else if ("other".equalsIgnoreCase(protection)) {
            where.add("NOT s.is_protected");
        }
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(s.code ILIKE :q OR s.common_name ILIKE :q OR s.name_si ILIKE :q OR s.name_ta ILIKE :q "
                    + "OR s.scientific_name ILIKE :q OR s.trade_group ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM admin.species s" + filter, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<SpeciesView> rows = jdbc.query(COLUMNS + filter + " ORDER BY s.active DESC, s.common_name, s.code LIMIT :limit OFFSET :offset",
                p, (rs, i) -> view(rs));
        return new PageResponse<>(rows, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public SpeciesView get(String code) {
        return jdbc.query(COLUMNS + " WHERE s.code = :code", new MapSqlParameterSource("code", normal(code)), (rs, i) -> view(rs))
                .stream().findFirst().orElseThrow(() -> new NotFoundException("admin.species", code));
    }

    @Transactional(readOnly = true)
    public SpeciesSummaryResponse summary() {
        return jdbc.getJdbcTemplate().queryForObject(
                "SELECT count(*) AS total, count(*) FILTER (WHERE is_protected) AS protected_count FROM admin.species WHERE active",
                (rs, i) -> new SpeciesSummaryResponse(rs.getLong("total"), rs.getLong("protected_count")));
    }

    @Transactional
    public SpeciesView create(SpeciesInput in) {
        String code = normal(in.code());
        Integer taken = jdbc.queryForObject("SELECT count(*) FROM admin.species WHERE code = :code", new MapSqlParameterSource("code", code),
                Integer.class);
        if (taken != null && taken > 0) {
            throw new ApiException(MasterDataErrorCode.DUPLICATE_CODE, "Species code " + code + " is already used (codes are never reused)");
        }
        jdbc.update("""
                INSERT INTO admin.species (code, scientific_name, common_name, name_si, name_ta, trade_group, density_kg_m3,
                                           yield_target_pct, allowed_grades, is_protected, special_permit, legal_reference, active,
                                           created_by, updated_by)
                VALUES (:code, :scientific, :nameEn, :nameSi, :nameTa, :tradeGroup, :density, :yieldTarget, CAST(:grades AS jsonb),
                        :protected, :special, :legalRef, true, :me, :me)
                """, params(in).addValue("code", code));
        SpeciesView out = get(code);
        audit.record("CREATE", "admin.species", out.id(), null, withoutUsage(out));
        return out;
    }

    /** Edits everything except the code (FR-57.1). Audited with the old and new values (FR-57.4). */
    @Transactional
    public SpeciesView update(String code, SpeciesInput in) {
        SpeciesView before = get(code);
        if (in.code() != null && !normal(in.code()).equals(before.code())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The species code cannot change");
        }
        if (in.version() != null && in.version() != before.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This species was changed by someone else (you have version "
                    + in.version() + ", the current version is " + before.version() + "). Reload it and try again.");
        }
        if (!in.protectedSpecies() && onRegisterAsProtected(before.id())) {
            throw new ApiException(MasterDataErrorCode.PROTECTED_BY_REGISTER, before.nameEn()
                    + " is on the protected species register. Change its status there first.", Map.of("field", "protectedSpecies"));
        }
        jdbc.update("""
                UPDATE admin.species
                   SET scientific_name = :scientific, common_name = :nameEn, name_si = :nameSi, name_ta = :nameTa,
                       trade_group = :tradeGroup, density_kg_m3 = :density, yield_target_pct = :yieldTarget,
                       allowed_grades = CAST(:grades AS jsonb), is_protected = :protected, special_permit = :special,
                       legal_reference = :legalRef, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE code = :code
                """, params(in).addValue("code", before.code()));
        SpeciesView after = get(before.code());
        audit.record("UPDATE", "admin.species", after.id(), withoutUsage(before), withoutUsage(after));
        return after;
    }

    /**
     * Deactivates with a reason. Refused (SPECIES_IN_USE) while an open felling permit has a quota for the species
     * or stock of it is on hand: close those first.
     */
    @Transactional
    public SpeciesView deactivate(String code, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A reason is required to deactivate a species");
        }
        SpeciesView before = get(code);
        Long openPermits = jdbc.queryForObject("""
                SELECT count(DISTINCT q.permit_id) FROM licence.permit_species_quotas q
                  JOIN licence.felling_permits f ON f.id = q.permit_id
                 WHERE q.species_id = :id AND f.status IN ('DRAFT', 'PENDING', 'ACTIVE', 'SUSPENDED')
                """, new MapSqlParameterSource("id", before.id()), Long.class);
        if ((openPermits != null && openPermits > 0) || before.usage().stockItems() > 0) {
            throw new ApiException(MasterDataErrorCode.SPECIES_IN_USE, before.nameEn() + " is on " + openPermits
                    + " open felling permit(s) and " + before.usage().stockItems() + " stock item(s) with stock on hand");
        }
        return setActive(before, false, reason.trim());
    }

    @Transactional
    public SpeciesView reactivate(String code) {
        return setActive(get(code), true, null);
    }

    private SpeciesView setActive(SpeciesView before, boolean active, String reason) {
        jdbc.update("UPDATE admin.species SET active = :active, deactivation_reason = :reason, updated_at = now(), updated_by = :me, "
                + "version = version + 1 WHERE id = :id", new MapSqlParameterSource("active", active).addValue("reason", reason)
                .addValue("me", CurrentUser.idOrNull()).addValue("id", before.id()));
        SpeciesView after = get(before.code());
        java.util.Map<String, Object> change = new java.util.LinkedHashMap<>();
        change.put("active", active);
        change.put("reason", reason);
        audit.record(active ? "REACTIVATE" : "DEACTIVATE", "admin.species", after.id(), java.util.Map.of("active", !active), change);
        return after;
    }

    private boolean onRegisterAsProtected(Long speciesId) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM site.protected_species WHERE species_id = :id AND status = 'PROTECTED'",
                new MapSqlParameterSource("id", speciesId), Integer.class);
        return n != null && n > 0;
    }

    // ---- for other modules -------------------------------------------------------------------------------------

    /** FR-13: the protected species list sets the BR-02 flag that the survey (FR-11) reads. */
    @Transactional
    public void setProtected(Long id, boolean isProtected) {
        int changed = jdbc.update("""
                UPDATE admin.species SET is_protected = :p, version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id AND is_protected <> :p""",
                new MapSqlParameterSource("id", id).addValue("p", isProtected).addValue("me", CurrentUser.idOrNull()));
        if (changed > 0) {
            audit.record("UPDATE", "admin.species", id, Map.of("isProtected", !isProtected), Map.of("isProtected", isProtected));
        }
    }

    @Transactional(readOnly = true)
    public Optional<SpeciesRef> byId(Long id) {
        return jdbc.query("SELECT id, code, common_name, is_protected, special_permit, active FROM admin.species WHERE id = :id",
                new MapSqlParameterSource("id", id), (rs, i) -> ref(rs)).stream().findFirst();
    }

    /** By code, English name, Sinhala or Tamil name, ignoring case and extra spaces (BR-02 wording). */
    @Transactional(readOnly = true)
    public Optional<SpeciesRef> find(String codeOrName) {
        if (codeOrName == null || codeOrName.isBlank()) {
            return Optional.empty();
        }
        String key = codeOrName.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return jdbc.query("""
                SELECT id, code, common_name, is_protected, special_permit, active FROM admin.species
                 WHERE lower(code) = :k OR lower(regexp_replace(trim(common_name), '\\s+', ' ', 'g')) = :k
                    OR lower(trim(name_si)) = :k OR lower(trim(name_ta)) = :k
                 ORDER BY active DESC, id LIMIT 1
                """, new MapSqlParameterSource("k", key), (rs, i) -> ref(rs)).stream().findFirst();
    }

    @Transactional(readOnly = true)
    public List<SpeciesRef> activeRefs() {
        return jdbc.query("SELECT id, code, common_name, is_protected, special_permit, active FROM admin.species WHERE active ORDER BY common_name",
                (rs, i) -> ref(rs));
    }

    // ---------------------------------------------------------------------------------------------------------

    private MapSqlParameterSource params(SpeciesInput in) {
        try {
            return new MapSqlParameterSource()
                    .addValue("scientific", blankToNull(in.scientificName())).addValue("nameEn", in.nameEn().trim())
                    .addValue("nameSi", blankToNull(in.nameSi())).addValue("nameTa", blankToNull(in.nameTa()))
                    .addValue("tradeGroup", blankToNull(in.tradeGroup())).addValue("density", in.airDryDensity())
                    .addValue("yieldTarget", in.yieldTargetPct())
                    .addValue("grades", objectMapper.writeValueAsString(in.allowedGrades().stream().map(String::trim).distinct().toList()))
                    .addValue("protected", in.protectedSpecies()).addValue("special", in.specialPermit() || in.protectedSpecies())
                    .addValue("legalRef", blankToNull(in.legalReference())).addValue("me", CurrentUser.idOrNull());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private SpeciesView view(ResultSet rs) throws SQLException {
        List<String> grades;
        try {
            grades = rs.getString("allowed_grades") == null ? List.of() : objectMapper.readValue(rs.getString("allowed_grades"), STRINGS);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
        return new SpeciesView(rs.getLong("id"), rs.getString("code"), rs.getString("scientific_name"), rs.getString("common_name"),
                rs.getString("name_si"), rs.getString("name_ta"), rs.getString("trade_group"), rs.getBigDecimal("density_kg_m3"),
                rs.getBigDecimal("yield_target_pct"), grades, rs.getBoolean("is_protected"), rs.getBoolean("special_permit"),
                rs.getString("legal_reference"), rs.getBoolean("active"), rs.getString("deactivation_reason"),
                rs.getTimestamp("updated_at").toInstant(), rs.getLong("version"),
                new SpeciesView.Usage(rs.getLong("u_permits"), rs.getLong("u_trees"), rs.getLong("u_logs"), rs.getLong("u_stock"),
                        rs.getLong("u_prices")));
    }

    private static SpeciesRef ref(ResultSet rs) throws SQLException {
        return new SpeciesRef(rs.getLong("id"), rs.getString("code"), rs.getString("common_name"), rs.getBoolean("is_protected"),
                rs.getBoolean("special_permit"), rs.getBoolean("active"));
    }

    private static SpeciesView withoutUsage(SpeciesView v) {
        return new SpeciesView(v.id(), v.code(), v.scientificName(), v.nameEn(), v.nameSi(), v.nameTa(), v.tradeGroup(),
                v.airDryDensity(), v.yieldTargetPct(), v.allowedGrades(), v.protectedSpecies(), v.specialPermit(), v.legalReference(),
                v.active(), v.deactivationReason(), null, v.version(), null);
    }

    private static String normal(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
