package lk.timbertrack.site.fr13_protected_species.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesService;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesService.SpeciesRef;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr11_tree_survey.service.TreeSurveyService;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesInput;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-13 Protected species (screen S-03.5): the list BR-02 reads. PROTECTED can never be felled, RESTRICTED only under
 * a permit that names it (FR-12 checks the permit's species), DELISTED is off the list. Nothing is deleted (BR-09).
 *
 * <p>The list keeps the master data flag (FR-57 {@code is_protected}, read by the FR-11 survey) in step. When a species
 * becomes PROTECTED, its pending and approved (not felled) trees become PROTECTED; when it stops being protected, its
 * PROTECTED trees go back to the approval queue. Each tree moved is an event on the species.
 */
@Service
public class ProtectedSpeciesService {

    public static final String TABLE = "site.protected_species";
    /** BR-09: same minimum as the frontend (REASON_MIN). */
    public static final int REASON_MIN = 10;
    private static final Set<String> STATUSES = Set.of("PROTECTED", "RESTRICTED", "DELISTED");

    private static final String COLUMNS = """
            SELECT ps.id, sp.id AS species_id, sp.code, sp.common_name, COALESCE(ps.scientific_name, sp.scientific_name) AS scientific_name,
                   ps.status, ps.authority, ps.legal_ref, ps.updated_at, u.full_name AS updated_by_name, ps.version,
                   (SELECT count(*) FROM site.trees t WHERE t.species_id = ps.species_id) AS trees
              FROM site.protected_species ps
              JOIN admin.species sp ON sp.id = ps.species_id
              LEFT JOIN auth.users u ON u.id = ps.updated_by
            """;

    private record Row(long id, Long speciesId, String code, String name, String scientificName, String status, String authority,
            String reference, LocalDate updatedAt, String updatedBy, long version, int trees) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final SpeciesService species;
    private final TreeSurveyService trees;

    public ProtectedSpeciesService(NamedParameterJdbcTemplate jdbc, AuditService audit, SpeciesService species, TreeSurveyService trees) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.species = species;
        this.trees = trees;
    }

    /** The list, A to Z. Filters: q (name, code, scientific name, reference), status. */
    @Transactional(readOnly = true)
    public PageResponse<ProtectedSpeciesView> list(PageQuery page, String status) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(sp.common_name ILIKE :q OR sp.code ILIKE :q OR COALESCE(ps.scientific_name, sp.scientific_name) ILIKE :q OR ps.legal_ref ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            if (!STATUSES.contains(s)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown status " + status);
            }
            where.add("ps.status = :status");
            p.addValue("status", s);
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("""
                SELECT count(*) FROM site.protected_species ps JOIN admin.species sp ON sp.id = ps.species_id""" + filter, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(COLUMNS + filter + " ORDER BY lower(sp.common_name), ps.id LIMIT :limit OFFSET :offset", p, (rs, i) -> row(rs));
        Map<Long, List<ProtectedSpeciesView.Event>> history = history(rows.stream().map(Row::id).toList());
        return new PageResponse<>(rows.stream().map(r -> view(r, history.getOrDefault(r.id(), List.of()))).toList(),
                page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public ProtectedSpeciesView get(Long id) {
        Row r = find(id).orElseThrow(() -> notFound(id));
        return view(r, history(List.of(r.id())).getOrDefault(r.id(), List.of()));
    }

    @Transactional
    public ProtectedSpeciesView create(ProtectedSpeciesInput in) {
        SpeciesRef sp = resolve(in.name(), null);
        Long me = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO site.protected_species (species_id, scientific_name, status, authority, legal_ref, active, created_by, updated_by)
                VALUES (:species, :scientific, :status, :authority, :reference, :active, :me, :me) RETURNING id""",
                params(in).addValue("species", sp.id()).addValue("me", me), Long.class);
        event(id, null, "ADDED", null, null, in.status(), me);
        applyStatus(id, sp.id(), null, in.status(), me);
        ProtectedSpeciesView out = get(id);
        audit.record("CREATE", TABLE, id, null, out);
        return out;
    }

    @Transactional
    public ProtectedSpeciesView update(Long id, ProtectedSpeciesInput in) {
        String reason = in.reason() == null ? "" : in.reason().trim();
        if (reason.length() < REASON_MIN) {
            throw new ApiException(ProtectedSpeciesErrorCode.REASON_REQUIRED, "Give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "reason"));
        }
        Row current = jdbc.query(COLUMNS + " WHERE ps.id = :id FOR UPDATE OF ps", new MapSqlParameterSource("id", id), (rs, i) -> row(rs))
                .stream().findFirst().orElseThrow(() -> notFound(id));
        if (in.version() != null && in.version() != current.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This species was changed by someone else. Reload it and try again.");
        }
        ProtectedSpeciesView before = get(id);
        SpeciesRef sp = resolve(in.name(), id);
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE site.protected_species SET species_id = :species, scientific_name = :scientific, status = :status, authority = :authority,
                       legal_ref = :reference, active = :active, reason = :reason, version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", params(in).addValue("species", sp.id()).addValue("reason", reason).addValue("me", me).addValue("id", id));
        boolean statusChanged = !current.status().equals(in.status());
        event(id, null, "UPDATED", reason, statusChanged ? current.status() : null, statusChanged ? in.status() : null, me);
        if (!sp.id().equals(current.speciesId())) {
            // The entry now names another species: the old one is no longer on the list.
            applyStatus(id, current.speciesId(), current.status(), "DELISTED", me);
            applyStatus(id, sp.id(), null, in.status(), me);
        } else if (statusChanged) {
            applyStatus(id, sp.id(), current.status(), in.status(), me);
        }
        ProtectedSpeciesView after = get(id);
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    // ---- for other modules --------------------------------------------------------------------------------------

    /** BR-02: is this master data species on the list as PROTECTED? */
    @Transactional(readOnly = true)
    public boolean isProtected(Long speciesId) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM site.protected_species WHERE species_id = :id AND status = 'PROTECTED'",
                new MapSqlParameterSource("id", speciesId), Integer.class);
        return n != null && n > 0;
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    /** Keeps the FR-57 flag in step and flags or releases the species' trees. */
    private void applyStatus(Long entryId, Long speciesId, String from, String to, Long me) {
        boolean wasProtected = "PROTECTED".equals(from);
        boolean nowProtected = "PROTECTED".equals(to);
        species.setProtected(speciesId, nowProtected);
        if (nowProtected && !wasProtected) {
            for (Long tree : trees.treeIdsOfSpecies(speciesId, Set.of("PENDING_APPROVAL", "APPROVED"))) {
                trees.changeStatus(tree, Set.of("PENDING_APPROVAL", "APPROVED"), "PROTECTED", "PROTECT", Map.of("protectedSpeciesId", entryId));
                event(entryId, tree, "TREE_FLAGGED", null, null, null, me);
            }
        } else if (wasProtected && !nowProtected) {
            for (Long tree : trees.treeIdsOfSpecies(speciesId, Set.of("PROTECTED"))) {
                trees.changeStatus(tree, Set.of("PROTECTED"), "PENDING_APPROVAL", "RELEASE", Map.of("protectedSpeciesId", entryId));
                event(entryId, tree, "TREE_RELEASED", null, null, null, me);
            }
        }
    }

    private SpeciesRef resolve(String name, Long ignoreEntryId) {
        SpeciesRef sp = species.find(name).orElseThrow(() -> new ApiException(ProtectedSpeciesErrorCode.UNKNOWN_SPECIES,
                name.trim() + " is not in the species master data. Add it there first.", Map.of("field", "name")));
        Integer taken = jdbc.queryForObject("SELECT count(*) FROM site.protected_species WHERE species_id = :species AND id <> :id",
                new MapSqlParameterSource("species", sp.id()).addValue("id", ignoreEntryId == null ? -1L : ignoreEntryId), Integer.class);
        if (taken != null && taken > 0) {
            throw new ApiException(ProtectedSpeciesErrorCode.DUPLICATE, sp.name() + " is already on the list", Map.of("field", "name"));
        }
        return sp;
    }

    private static MapSqlParameterSource params(ProtectedSpeciesInput in) {
        String scientific = in.scientificName() == null || in.scientificName().isBlank() ? null : in.scientificName().trim();
        return new MapSqlParameterSource("scientific", scientific).addValue("status", in.status()).addValue("authority", in.authority())
                .addValue("reference", in.reference().trim()).addValue("active", !"DELISTED".equals(in.status()));
    }

    private void event(Long entryId, Long treeId, String event, String note, String from, String to, Long by) {
        jdbc.update("""
                INSERT INTO site.protected_species_events (protected_species_id, tree_id, event, note, from_status, to_status, by_user, at,
                                                           created_by, updated_by)
                VALUES (:entry, :tree, :event, :note, :from, :to, :by, now(), :by, :by)""",
                new MapSqlParameterSource("entry", entryId).addValue("tree", treeId).addValue("event", event).addValue("note", note)
                        .addValue("from", from).addValue("to", to).addValue("by", by));
    }

    private Map<Long, List<ProtectedSpeciesView.Event>> history(List<Long> ids) {
        Map<Long, List<ProtectedSpeciesView.Event>> out = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return out;
        }
        jdbc.query("""
                SELECT e.protected_species_id, e.event, u.full_name, e.at, e.note, e.from_status, e.to_status
                  FROM site.protected_species_events e LEFT JOIN auth.users u ON u.id = e.by_user
                 WHERE e.protected_species_id IN (:ids) AND e.event IN ('ADDED', 'UPDATED') ORDER BY e.at, e.id""",
                new MapSqlParameterSource("ids", ids), rs -> {
                    Timestamp at = rs.getTimestamp("at");
                    out.computeIfAbsent(rs.getLong("protected_species_id"), k -> new ArrayList<>()).add(new ProtectedSpeciesView.Event(
                            rs.getString("event"), rs.getString("full_name"), at == null ? null : at.toInstant(),
                            rs.getString("note") == null ? "" : rs.getString("note"), rs.getString("from_status"), rs.getString("to_status")));
                });
        return out;
    }

    private Optional<Row> find(Long id) {
        return jdbc.query(COLUMNS + " WHERE ps.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> row(rs)).stream().findFirst();
    }

    private static ApiException notFound(Long id) {
        return new ApiException(PlatformErrorCode.NOT_FOUND, "Protected species entry " + id + " was not found");
    }

    private static Row row(ResultSet rs) throws SQLException {
        Timestamp updated = rs.getTimestamp("updated_at");
        return new Row(rs.getLong("id"), rs.getLong("species_id"), rs.getString("code"), rs.getString("common_name"),
                rs.getString("scientific_name"), rs.getString("status"), rs.getString("authority"), rs.getString("legal_ref"),
                updated == null ? null : updated.toInstant().atZone(CompanyClock.ZONE).toLocalDate(), rs.getString("updated_by_name"),
                rs.getLong("version"), rs.getInt("trees"));
    }

    private static ProtectedSpeciesView view(Row r, List<ProtectedSpeciesView.Event> history) {
        return new ProtectedSpeciesView(r.id(), r.code(), r.name(), r.scientificName() == null ? "" : r.scientificName(), r.status(),
                r.authority() == null ? "OTHER" : r.authority(), r.reference() == null ? "" : r.reference(), r.trees(), r.updatedAt(),
                r.updatedBy() == null ? "" : r.updatedBy(), history, r.version());
    }
}
