package lk.timbertrack.site.fr14_replanting.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr10_site_lot.service.SiteLotService;
import lk.timbertrack.site.fr10_site_lot.service.SiteLotService.LotRef;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingFormOptions;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingInput;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-14 Replanting (screen S-03.6): planting jobs on a lot, with a survival check once done. Never deleted (BR-09):
 * a job that will not happen is cancelled with a reason; every change needs a reason and is kept as an event.
 * Teams are the FR-15 felling teams (read by SQL so the site module does not depend on the felling module).
 */
@Service
public class ReplantingService {

    public static final String TABLE = "site.replanting_records";
    /** BR-09: same minimum as the frontend (REASON_MIN). */
    public static final int REASON_MIN = 10;
    private static final Set<String> STATUSES = Set.of("PLANNED", "IN_PROGRESS", "COMPLETED", "CANCELLED");

    private static final String COLUMNS = """
            SELECT r.id, r.record_no, r.planted_on, r.lot_id, COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS site_lot,
                   sp.common_name AS species, r.seedlings, r.surviving_count, r.checked_on, r.survival_pct, tm.team_code,
                   COALESCE(tm.name, tm.team_code) AS team_name, r.supervisor, r.notes, r.status, r.cancel_reason,
                   cu.full_name AS created_by_name, r.created_at, r.version
              FROM site.replanting_records r
              LEFT JOIN site.lots lo ON lo.id = r.lot_id
              LEFT JOIN site.sites s ON s.id = lo.site_id
              LEFT JOIN admin.species sp ON sp.id = r.species_id
              LEFT JOIN felling.teams tm ON tm.id = r.team_id
              LEFT JOIN auth.users cu ON cu.id = r.created_by
            """;

    /** People who can supervise replanting: active users with a role that may update felling work (not ADMIN). */
    private static final String SUPERVISORS = """
            SELECT DISTINCT u.full_name FROM auth.users u
              JOIN auth.user_roles ur ON ur.user_id = u.id
              JOIN auth.roles ro ON ro.id = ur.role_id AND ro.code <> 'ADMIN'
              JOIN auth.role_permissions rp ON rp.role_id = ur.role_id AND rp.area = 'TREES_FELLING' AND rp.can_update
             WHERE u.status = 'ACTIVE' ORDER BY 1
            """;

    private record Team(Long id, String code, String name, String leader) {
    }

    private record Checked(LotRef lot, SpeciesRef species, Team team, String supervisor, int treeCount, Integer surviving,
            LocalDate lastCheck, BigDecimal survivalPct) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final SiteLotService lots;
    private final SpeciesService species;

    public ReplantingService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, SiteLotService lots,
            SpeciesService species) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.lots = lots;
        this.species = species;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** Newest planting first. Filters: q (record, site, lot, species, team, supervisor), status, siteLotId, from / to (planting date). */
    @Transactional(readOnly = true)
    public PageResponse<ReplantingView> list(PageQuery page, String status, Long siteLotId, LocalDate from, LocalDate to) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(r.record_no ILIKE :q OR s.name ILIKE :q OR lo.lot_no ILIKE :q OR sp.common_name ILIKE :q OR tm.name ILIKE :q "
                    + "OR tm.team_code ILIKE :q OR r.supervisor ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            if (!STATUSES.contains(s)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown status " + status);
            }
            where.add("r.status = :status");
            p.addValue("status", s);
        }
        if (siteLotId != null) {
            where.add("r.lot_id = :lot");
            p.addValue("lot", siteLotId);
        }
        if (from != null) {
            where.add("r.planted_on >= :from");
            p.addValue("from", from);
        }
        if (to != null) {
            where.add("r.planted_on <= :to");
            p.addValue("to", to);
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM (" + COLUMNS + filter + ") c", p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<ReplantingView> rows = jdbc.query(COLUMNS + filter + " ORDER BY r.planted_on DESC NULLS LAST, r.id DESC LIMIT :limit OFFSET :offset",
                p, (rs, i) -> view(rs, List.of()));
        Map<Long, List<ReplantingView.Event>> history = history(rows.stream().map(v -> Long.valueOf(v.id())).toList());
        return new PageResponse<>(rows.stream().map(v -> withHistory(v, history.getOrDefault(Long.valueOf(v.id()), List.of()))).toList(),
                page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public ReplantingView get(Long id) {
        ReplantingView v = find(id).orElseThrow(() -> notFound(id));
        return withHistory(v, history(List.of(id)).getOrDefault(id, List.of()));
    }

    @Transactional(readOnly = true)
    public ReplantingFormOptions formOptions() {
        return new ReplantingFormOptions(
                lots.allLots().stream().map(l -> new ReplantingFormOptions.Option(String.valueOf(l.id()), l.siteName() + " / " + l.lotNo())).toList(),
                teams().stream().map(t -> new ReplantingFormOptions.Team(t.code(), t.name(), t.leader() == null ? "" : t.leader())).toList(),
                species.activeRefs().stream().map(SpeciesRef::name).toList(),
                jdbc.getJdbcTemplate().queryForList(SUPERVISORS, String.class));
    }

    // ---- changes ------------------------------------------------------------------------------------------------

    @Transactional
    public ReplantingView create(ReplantingInput in) {
        LocalDate today = CompanyClock.today();
        if ("PLANNED".equals(in.status()) && in.plantingDate().isBefore(today)) {
            throw invalid("plantingDate", "A planned job can't be in the past");
        }
        Checked c = check(in, null);
        Long me = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO site.replanting_records (record_no, site_id, lot_id, species_id, seedlings, planted_on, surviving_count, checked_on,
                                                     survival_pct, team_id, supervisor, notes, status, created_by, updated_by)
                VALUES (:no, :site, :lot, :species, :count, :planted, :surviving, :checked, :pct, :team, :supervisor, :notes, :status, :me, :me)
                RETURNING id""", params(in, c).addValue("no", references.next("RP")).addValue("me", me), Long.class);
        event(id, "CREATED", null, me);
        ReplantingView out = get(id);
        audit.record("CREATE", TABLE, id, null, out);
        return out;
    }

    @Transactional
    public ReplantingView update(Long id, ReplantingInput in) {
        String reason = requireReason(in.reason());
        Map<String, Object> current = lock(id);
        if ("CANCELLED".equals(current.get("status"))) {
            throw new ApiException(ReplantingErrorCode.CANCELLED, "A cancelled job can't be changed");
        }
        if (in.version() == null) {
            throw invalid("version", "Give the current record version");
        }
        if (in.version() != ((Number) current.get("version")).longValue()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This record was changed by someone else. Reload it and try again.");
        }
        ReplantingView before = get(id);
        Checked c = check(in, (String) current.get("supervisor"));
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE site.replanting_records SET site_id = :site, lot_id = :lot, species_id = :species, seedlings = :count, planted_on = :planted,
                       surviving_count = :surviving, checked_on = :checked, survival_pct = :pct, team_id = :team, supervisor = :supervisor,
                       notes = :notes, status = :status, version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", params(in, c).addValue("me", me).addValue("id", id));
        event(id, "UPDATED", reason, me);
        ReplantingView after = get(id);
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    @Transactional
    public ReplantingView cancel(Long id, String reasonText) {
        String reason = requireReason(reasonText);
        Map<String, Object> current = lock(id);
        if ("CANCELLED".equals(current.get("status"))) {
            throw new ApiException(ReplantingErrorCode.CANCELLED, "This job is already cancelled");
        }
        if ("COMPLETED".equals(current.get("status"))) {
            throw new ApiException(ReplantingErrorCode.COMPLETED, "A completed job can't be cancelled");
        }
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE site.replanting_records SET status = 'CANCELLED', cancel_reason = :reason, version = version + 1, updated_at = now(),
                       updated_by = :me WHERE id = :id""", new MapSqlParameterSource("reason", reason).addValue("me", me).addValue("id", id));
        event(id, "CANCELLED", reason, me);
        audit.record("CANCEL", TABLE, id, Map.of("status", current.get("status")), Map.of("status", "CANCELLED", "reason", reason));
        return get(id);
    }

    // ---- checks -------------------------------------------------------------------------------------------------

    /** The same rules as the form (frontend schemas/replanting.schema.ts). */
    private Checked check(ReplantingInput in, String currentSupervisor) {
        LocalDate today = CompanyClock.today();
        if (!"PLANNED".equals(in.status()) && in.plantingDate().isAfter(today)) {
            throw invalid("plantingDate", "Work that has started or is done can't be in the future");
        }
        Integer surviving = in.survivingCount();
        if (surviving != null) {
            if (!"COMPLETED".equals(in.status())) {
                throw invalid("survivingCount", "Survival is checked once the job is completed");
            }
            if (surviving > in.treeCount()) {
                throw invalid("survivingCount", "More seedlings alive than were planted");
            }
            if (in.lastCheckDate() == null) {
                throw invalid("lastCheckDate", "Give the date of the survival check");
            }
        }
        if (in.lastCheckDate() != null) {
            if (!"COMPLETED".equals(in.status())) {
                throw invalid("lastCheckDate", "Survival is checked once the job is completed");
            }
            if (surviving == null) {
                throw invalid("survivingCount", "Give the surviving seedling count");
            }
            if (in.lastCheckDate().isAfter(today)) {
                throw invalid("lastCheckDate", "The check date can't be in the future");
            }
            if (in.lastCheckDate().isBefore(in.plantingDate())) {
                throw invalid("lastCheckDate", "The check can't be before the planting");
            }
        }
        LotRef lot = lots.lotRef(in.siteLotId()).orElseThrow(() -> new ApiException(ReplantingErrorCode.UNKNOWN_LOT,
                "Lot " + in.siteLotId() + " was not found", Map.of("field", "siteLotId")));
        SpeciesRef sp = species.find(in.species()).filter(SpeciesRef::active).orElseThrow(() -> new ApiException(
                ReplantingErrorCode.UNKNOWN_SPECIES, "Unknown species " + in.species(), Map.of("field", "species")));
        Team team = team(in.teamId()).orElseThrow(() -> new ApiException(ReplantingErrorCode.UNKNOWN_TEAM,
                "Unknown or inactive team " + in.teamId(), Map.of("field", "teamId")));
        String supervisor = in.supervisor().trim();
        boolean known = supervisor.equals(currentSupervisor)
                || jdbc.getJdbcTemplate().queryForList(SUPERVISORS, String.class).stream().anyMatch(supervisor::equalsIgnoreCase);
        if (!known) {
            throw new ApiException(ReplantingErrorCode.UNKNOWN_SUPERVISOR, supervisor + " can't supervise replanting",
                    Map.of("field", "supervisor"));
        }
        BigDecimal pct = surviving == null ? null
                : BigDecimal.valueOf(surviving * 100L).divide(BigDecimal.valueOf(in.treeCount()), 2, RoundingMode.HALF_UP);
        return new Checked(lot, sp, team, supervisor, in.treeCount(), surviving, in.lastCheckDate(), pct);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private List<Team> teams() {
        return jdbc.query("""
                SELECT t.id, t.team_code, COALESCE(t.name, t.team_code) AS name, u.full_name FROM felling.teams t
                  LEFT JOIN auth.users u ON u.id = t.leader_user_id WHERE t.active ORDER BY t.team_code""",
                (rs, i) -> new Team(rs.getLong("id"), rs.getString("team_code"), rs.getString("name"), rs.getString("full_name")));
    }

    private Optional<Team> team(String codeOrId) {
        String key = codeOrId.trim();
        return teams().stream().filter(t -> t.code().equalsIgnoreCase(key) || String.valueOf(t.id()).equals(key)).findFirst();
    }

    private static MapSqlParameterSource params(ReplantingInput in, Checked c) {
        return new MapSqlParameterSource("site", c.lot().siteId()).addValue("lot", c.lot().id()).addValue("species", c.species().id())
                .addValue("count", c.treeCount()).addValue("planted", in.plantingDate()).addValue("surviving", c.surviving())
                .addValue("checked", c.lastCheck()).addValue("pct", c.survivalPct()).addValue("team", c.team().id())
                .addValue("supervisor", c.supervisor()).addValue("notes", in.notes() == null || in.notes().isBlank() ? null : in.notes().trim())
                .addValue("status", in.status());
    }

    private Map<String, Object> lock(Long id) {
        return jdbc.queryForList("SELECT status, version, supervisor FROM site.replanting_records WHERE id = :id FOR UPDATE",
                new MapSqlParameterSource("id", id)).stream().findFirst().orElseThrow(() -> notFound(id));
    }

    private void event(Long recordId, String action, String note, Long by) {
        jdbc.update("""
                INSERT INTO site.replanting_events (record_id, action, note, by_user, created_by, updated_by)
                VALUES (:record, :action, :note, :by, :by, :by)""",
                new MapSqlParameterSource("record", recordId).addValue("action", action).addValue("note", note).addValue("by", by));
    }

    private Map<Long, List<ReplantingView.Event>> history(List<Long> ids) {
        Map<Long, List<ReplantingView.Event>> out = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return out;
        }
        jdbc.query("""
                SELECT e.record_id, e.action, u.full_name, e.at, e.note FROM site.replanting_events e
                  LEFT JOIN auth.users u ON u.id = e.by_user WHERE e.record_id IN (:ids) ORDER BY e.at, e.id""",
                new MapSqlParameterSource("ids", ids), rs -> {
                    out.computeIfAbsent(rs.getLong("record_id"), k -> new ArrayList<>()).add(new ReplantingView.Event(rs.getString("action"),
                            rs.getString("full_name"), rs.getTimestamp("at").toInstant(), rs.getString("note") == null ? "" : rs.getString("note")));
                });
        return out;
    }

    private Optional<ReplantingView> find(Long id) {
        return jdbc.query(COLUMNS + " WHERE r.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs, List.of())).stream().findFirst();
    }

    private static String requireReason(String reason) {
        String why = reason == null ? "" : reason.trim();
        if (why.length() < REASON_MIN) {
            throw new ApiException(ReplantingErrorCode.REASON_REQUIRED, "Give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "reason"));
        }
        return why;
    }

    private static ApiException invalid(String field, String message) {
        return new ApiException(ReplantingErrorCode.INVALID_INPUT, message, Map.of("field", field));
    }

    private static ApiException notFound(Long id) {
        return new ApiException(PlatformErrorCode.NOT_FOUND, "Replanting record " + id + " was not found");
    }

    private static ReplantingView withHistory(ReplantingView v, List<ReplantingView.Event> history) {
        return new ReplantingView(v.id(), v.recordId(), v.plantingDate(), v.siteLotId(), v.siteLot(), v.species(), v.treeCount(),
                v.survivingCount(), v.lastCheckDate(), v.survivalPct(), v.teamId(), v.teamName(), v.supervisor(), v.notes(), v.status(),
                v.cancelReason(), v.createdBy(), v.createdAt(), history, v.version());
    }

    private static ReplantingView view(ResultSet rs, List<ReplantingView.Event> history) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        BigDecimal pct = rs.getBigDecimal("survival_pct");
        return new ReplantingView(String.valueOf(rs.getLong("id")), rs.getString("record_no"), rs.getObject("planted_on", LocalDate.class),
                rs.getObject("lot_id") == null ? "" : String.valueOf(rs.getLong("lot_id")), rs.getString("site_lot"), rs.getString("species"),
                rs.getInt("seedlings"), rs.getObject("surviving_count", Integer.class), rs.getObject("checked_on", LocalDate.class),
                pct == null ? null : pct.stripTrailingZeros().scale() < 0 ? pct.setScale(0, RoundingMode.HALF_UP) : pct.stripTrailingZeros(),
                rs.getString("team_code"), rs.getString("team_name"), rs.getString("supervisor"),
                rs.getString("notes") == null ? "" : rs.getString("notes"), rs.getString("status"), rs.getString("cancel_reason"),
                rs.getString("created_by_name"), created == null ? null : created.toInstant(), history, rs.getLong("version"));
    }
}
