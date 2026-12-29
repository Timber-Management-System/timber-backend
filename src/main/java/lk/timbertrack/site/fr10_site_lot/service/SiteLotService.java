package lk.timbertrack.site.fr10_site_lot.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr05_felling_permit.service.FellingPermitService;
import lk.timbertrack.licence.fr05_felling_permit.service.FellingPermitService.PermitRef;
import lk.timbertrack.site.fr10_site_lot.api.dto.CloseLotRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteLotFormOptions;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteLotInput;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteLotView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-10 Site and lot (screens S-03.1, S-03.2, S-03.8). The register works per lot; a site is found by name and
 * created the first time one of its lots is registered. Lots are never deleted (BR-09): they are closed.
 */
@Service
public class SiteLotService {

    /** A lot as other modules need it (FR-11 tree survey, FR-14 replanting, FR-15 work orders, FR-16 felled trees). */
    public record LotRef(Long id, String lotNo, Long siteId, String siteName, String status) {
    }

    public static final String LOTS = "site.lots";
    public static final String SITES = "site.sites";
    /** BR-09: same minimum as the frontend (ADJUSTMENT_REASON_MIN). */
    public static final int REASON_MIN = 10;
    /** The 25 districts of Sri Lanka (the same list as the frontend's DISTRICTS). */
    public static final List<String> DISTRICTS = List.of("Ampara", "Anuradhapura", "Badulla", "Batticaloa", "Colombo", "Galle",
            "Gampaha", "Hambantota", "Jaffna", "Kalutara", "Kandy", "Kegalle", "Kilinochchi", "Kurunegala", "Mannar", "Matale",
            "Matara", "Monaragala", "Mullaitivu", "Nuwara Eliya", "Polonnaruwa", "Puttalam", "Ratnapura", "Trincomalee", "Vavuniya");
    private static final Set<String> STATUSES = Set.of("ACTIVE", "SURVEY_PENDING", "QUOTA_USED", "CLOSED");
    private static final Set<String> OWNERSHIP = Set.of("STATE", "PRIVATE", "LEASED");

    /**
     * One row per lot. The lot's permit is its newest permit that is still in use (else the newest one); the status is
     * worked out here so it is never out of date: CLOSED, else QUOTA_USED when that permit's approved felling has reached
     * its volume quota, else SURVEY_PENDING while no tree is surveyed (rejected trees don't count), else ACTIVE.
     */
    private static final String VIEW = """
            SELECT * FROM (
              SELECT lo.id, lo.site_id, s.site_code, COALESCE(s.name, s.site_code) AS site_name, lo.lot_no, s.district,
                     COALESCE(lo.gn_division, s.gn_division) AS gn_division, lo.owner, COALESCE(lo.ownership, s.ownership) AS ownership,
                     lo.area_ha, pm.permit_no, lo.access_notes, COALESCE(lo.latitude, s.latitude) AS latitude,
                     COALESCE(lo.longitude, s.longitude) AS longitude, lo.closed_reason, lo.updated_at, lo.version,
                     COALESCE(tc.n, 0) AS tree_count,
                     CASE WHEN lo.status = 'CLOSED' THEN 'CLOSED'
                          WHEN pm.total_quota_m3 > 0 AND pm.used_m3 >= pm.total_quota_m3 THEN 'QUOTA_USED'
                          WHEN COALESCE(tc.n, 0) = 0 THEN 'SURVEY_PENDING'
                          ELSE 'ACTIVE' END AS status
                FROM site.lots lo
                JOIN site.sites s ON s.id = lo.site_id
                LEFT JOIN LATERAL (
                      SELECT p.permit_no, p.total_quota_m3,
                             (SELECT COALESCE(sum(e.volume_m3), 0) FROM licence.felling_entries e
                               WHERE e.permit_id = p.id AND e.status = 'APPROVED') AS used_m3
                        FROM licence.permit_lots pl
                        JOIN licence.felling_permits p ON p.id = pl.permit_id
                       WHERE pl.lot_id = lo.id AND p.status <> 'REJECTED'
                       ORDER BY (p.status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'DRAFT')) DESC, p.valid_from DESC NULLS LAST, p.id DESC
                       LIMIT 1) pm ON true
                LEFT JOIN LATERAL (
                      SELECT count(*) AS n FROM site.trees t WHERE t.lot_id = lo.id AND t.status <> 'REJECTED') tc ON true
            ) v
            """;

    private record SiteRow(Long id, String name, String district, String status) {
    }

    private record LotRow(Long id, Long siteId, String lotNo, String status, long version) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final FellingPermitService permits;

    public SiteLotService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, FellingPermitService permits) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.permits = permits;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** S-03.1 register. Filters: q (site, lot, owner or district), district, ownershipType, permit, status. */
    @Transactional(readOnly = true)
    public PageResponse<SiteLotView> list(PageQuery page, String district, String ownershipType, String permit, String status) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(v.site_name ILIKE :q OR v.lot_no ILIKE :q OR v.owner ILIKE :q OR v.district ILIKE :q OR v.site_code ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (district != null && !district.isBlank()) {
            where.add("lower(v.district) = lower(:district)");
            p.addValue("district", district.trim());
        }
        if (ownershipType != null && !ownershipType.isBlank()) {
            where.add("v.ownership = :ownership");
            p.addValue("ownership", ownershipType.trim().toUpperCase(Locale.ROOT));
        }
        if (permit != null && !permit.isBlank()) {
            where.add("upper(v.permit_no) = upper(:permit)");
            p.addValue("permit", permit.trim());
        }
        if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            if (!STATUSES.contains(s)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown status " + status);
            }
            where.add("v.status = :status");
            p.addValue("status", s);
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM (" + VIEW + filter + ") c", p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<SiteLotView> items = jdbc.query(VIEW + filter + " ORDER BY lower(v.site_name), lower(v.lot_no), v.id LIMIT :limit OFFSET :offset",
                p, (rs, i) -> view(rs));
        return new PageResponse<>(items, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public SiteLotView get(Long id) {
        return find(id).orElseThrow(() -> notFound(id));
    }

    /** S-03.2 drop-downs. */
    @Transactional(readOnly = true)
    public SiteLotFormOptions formOptions() {
        return new SiteLotFormOptions(DISTRICTS, permits.linkablePermits().stream()
                .map(p -> new SiteLotFormOptions.PermitOption(p.permitNo(), p.site(), p.status(), p.validUntil())).toList());
    }

    // ---- changes ------------------------------------------------------------------------------------------------

    @Transactional
    public SiteLotView create(SiteLotInput in) {
        String district = district(in.district());
        Long me = CurrentUser.idOrNull();
        SiteRow site = siteByName(in.siteName()).orElse(null);
        if (site == null) {
            site = createSite(in, district, me);
        } else {
            useSite(site, district, null);
        }
        requireFreeLotNo(site, in.lotNumber(), null);
        Long id = jdbc.queryForObject("""
                INSERT INTO site.lots (site_id, lot_no, area_ha, status, gn_division, owner, ownership, access_notes, latitude, longitude,
                                       created_by, updated_by)
                VALUES (:site, :lotNo, :area, 'OPEN', :gn, :owner, :ownership, :notes, :lat, :lng, :me, :me) RETURNING id""",
                lotParams(in).addValue("site", site.id()).addValue("me", me), Long.class);
        refreshSiteArea(site.id());
        String permitNo = blankToNull(in.permit());
        if (permitNo != null) {
            linkPermit(permitNo, site.id(), id);
        }
        SiteLotView out = get(id);
        audit.record("CREATE", LOTS, id, null, out);
        return out;
    }

    @Transactional
    public SiteLotView update(Long id, SiteLotInput in) {
        LotRow lot = lock(id);
        if ("CLOSED".equals(lot.status())) {
            throw new ApiException(SiteLotErrorCode.NOT_EDITABLE, "Lot " + lot.lotNo() + " is closed and can't be edited");
        }
        if (in.version() != null && in.version() != lot.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This lot was changed by someone else. Reload it and try again.");
        }
        SiteLotView before = get(id);
        String district = district(in.district());
        String wantPermit = blankToNull(in.permit());
        if (wantPermit == null && before.permit() != null) {
            throw new ApiException(SiteLotErrorCode.PERMIT_LINKED,
                    "Lot " + lot.lotNo() + " is on felling permit " + before.permit() + ". Change the permit's lots on the permit.");
        }
        Long me = CurrentUser.idOrNull();
        SiteRow site = siteByName(in.siteName()).orElse(null);
        boolean moving = site == null || !site.id().equals(lot.siteId());
        if (moving && (before.treeCount() > 0 || hasPermitLinks(id))) {
            throw new ApiException(SiteLotErrorCode.NOT_EDITABLE,
                    "Lot " + lot.lotNo() + " has surveyed trees or is on a permit, so it can't move to another site");
        }
        if (site == null) {
            site = createSite(in, district, me);
        } else {
            useSite(site, district, id);
        }
        requireFreeLotNo(site, in.lotNumber(), id);
        jdbc.update("""
                UPDATE site.lots SET site_id = :site, lot_no = :lotNo, area_ha = :area, gn_division = :gn, owner = :owner,
                       ownership = :ownership, access_notes = :notes, latitude = :lat, longitude = :lng,
                       version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", lotParams(in).addValue("site", site.id()).addValue("me", me).addValue("id", id));
        refreshSiteArea(site.id());
        if (moving) {
            refreshSiteArea(lot.siteId());
        }
        if (wantPermit != null && !wantPermit.equalsIgnoreCase(before.permit())) {
            linkPermit(wantPermit, site.id(), id);
        }
        SiteLotView after = get(id);
        audit.record("UPDATE", LOTS, id, before, after);
        return after;
    }

    /** Work on the lot is finished. When the last open lot of a site closes, the site is closed too. */
    @Transactional
    public SiteLotView close(Long id, CloseLotRequest body) {
        String reason = body == null || body.reason() == null ? "" : body.reason().trim();
        if (reason.length() < REASON_MIN) {
            throw new ApiException(SiteLotErrorCode.REASON_REQUIRED, "Give a reason of at least " + REASON_MIN + " characters");
        }
        LotRow lot = lock(id);
        if ("CLOSED".equals(lot.status())) {
            throw new ApiException(SiteLotErrorCode.NOT_EDITABLE, "Lot " + lot.lotNo() + " is already closed");
        }
        if (body.version() != null && body.version() != lot.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This lot was changed by someone else. Reload it and try again.");
        }
        SiteLotView before = get(id);
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("reason", reason).addValue("me", CurrentUser.idOrNull())
                .addValue("site", lot.siteId());
        jdbc.update("""
                UPDATE site.lots SET status = 'CLOSED', closed_reason = :reason, closed_at = now(), closed_by = :me,
                       version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", p);
        int siteClosed = jdbc.update("""
                UPDATE site.sites SET status = 'CLOSED', version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :site AND status <> 'CLOSED'
                   AND NOT EXISTS (SELECT 1 FROM site.lots WHERE site_id = :site AND status = 'OPEN')""", p);
        refreshSiteArea(lot.siteId());
        SiteLotView after = get(id);
        audit.record("CLOSE", LOTS, id, before, Map.of("status", "CLOSED", "reason", reason));
        if (siteClosed > 0) {
            audit.record("CLOSE", SITES, lot.siteId(), null, Map.of("status", "CLOSED", "lastLot", lot.lotNo()));
        }
        return after;
    }

    // ---- for other modules --------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<LotRef> lotRef(Long lotId) {
        return find(lotId).map(SiteLotService::ref);
    }

    /** Lots that are not closed, by site and lot (FR-11 tree survey, FR-14 replanting, FR-15 work orders drop-downs). */
    @Transactional(readOnly = true)
    public List<LotRef> openLots() {
        return jdbc.query(VIEW + " WHERE v.status <> 'CLOSED' ORDER BY lower(v.site_name), lower(v.lot_no), v.id", (rs, i) -> ref(view(rs)));
    }

    /** Every lot, closed ones too (FR-14 replanting happens after felling is finished). */
    @Transactional(readOnly = true)
    public List<LotRef> allLots() {
        return jdbc.query(VIEW + " ORDER BY lower(v.site_name), lower(v.lot_no), v.id", (rs, i) -> ref(view(rs)));
    }

    /** A lot by site name (or site code) and lot number, case ignored. */
    @Transactional(readOnly = true)
    public Optional<LotRef> findLot(String site, String lotNo) {
        if (site == null || site.isBlank() || lotNo == null || lotNo.isBlank()) {
            return Optional.empty();
        }
        return jdbc.query(VIEW + " WHERE (lower(v.site_name) = lower(:site) OR lower(v.site_code) = lower(:site)) AND lower(v.lot_no) = lower(:lot)",
                new MapSqlParameterSource("site", site.trim()).addValue("lot", lotNo.trim()), (rs, i) -> view(rs)).stream()
                .findFirst().map(SiteLotService::ref);
    }

    private static LotRef ref(SiteLotView v) {
        return new LotRef(Long.valueOf(v.id()), v.lotNumber(), Long.valueOf(v.siteId()), v.siteName(), v.status());
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private Optional<SiteLotView> find(Long id) {
        return jdbc.query(VIEW + " WHERE v.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs)).stream().findFirst();
    }

    private LotRow lock(Long id) {
        return jdbc.query("SELECT id, site_id, lot_no, status, version FROM site.lots WHERE id = :id FOR UPDATE",
                new MapSqlParameterSource("id", id),
                (rs, i) -> new LotRow(rs.getLong("id"), rs.getLong("site_id"), rs.getString("lot_no"), rs.getString("status"),
                        rs.getLong("version"))).stream().findFirst().orElseThrow(() -> notFound(id));
    }

    private Optional<SiteRow> siteByName(String name) {
        return jdbc.query("SELECT id, COALESCE(name, site_code) AS name, district, status FROM site.sites WHERE lower(name) = lower(:n) FOR UPDATE",
                new MapSqlParameterSource("n", name.trim()),
                (rs, i) -> new SiteRow(rs.getLong("id"), rs.getString("name"), rs.getString("district"), rs.getString("status")))
                .stream().findFirst();
    }

    private SiteRow createSite(SiteLotInput in, String district, Long me) {
        String code = references.next("SITE");
        Long id = jdbc.queryForObject("""
                INSERT INTO site.sites (site_code, name, district, gn_division, ownership, area_ha, latitude, longitude, created_by, updated_by)
                VALUES (:code, :name, :district, :gn, :ownership, 0, :lat, :lng, :me, :me) RETURNING id""",
                new MapSqlParameterSource("code", code).addValue("name", in.siteName().trim()).addValue("district", district)
                        .addValue("gn", blankToNull(in.gnDivision())).addValue("ownership", in.ownershipType())
                        .addValue("lat", in.latitude()).addValue("lng", in.longitude()).addValue("me", me), Long.class);
        audit.record("CREATE", SITES, id, null, Map.of("siteCode", code, "name", in.siteName().trim(), "district", district));
        return new SiteRow(id, in.siteName().trim(), district, "SURVEY_PENDING");
    }

    /** A site's lots must all be in one district; the district can change while this is the site's only lot. */
    private void useSite(SiteRow site, String district, Long lotId) {
        if ("CLOSED".equals(site.status())) {
            throw new ApiException(SiteLotErrorCode.NOT_EDITABLE, "Site " + site.name() + " is closed");
        }
        if (district.equalsIgnoreCase(site.district())) {
            return;
        }
        MapSqlParameterSource p = new MapSqlParameterSource("site", site.id()).addValue("lot", lotId == null ? -1L : lotId);
        Integer others = jdbc.queryForObject("SELECT count(*) FROM site.lots WHERE site_id = :site AND id <> :lot", p, Integer.class);
        if (site.district() != null && others != null && others > 0) {
            throw new ApiException(SiteLotErrorCode.SITE_DISTRICT_MISMATCH,
                    "Site " + site.name() + " is in " + site.district() + " district", Map.of("field", "district", "siteDistrict", site.district()));
        }
        jdbc.update("UPDATE site.sites SET district = :district, version = version + 1, updated_at = now(), updated_by = :me WHERE id = :site",
                p.addValue("district", district).addValue("me", CurrentUser.idOrNull()));
        audit.record("UPDATE", SITES, site.id(), Map.of("district", site.district() == null ? "" : site.district()), Map.of("district", district));
    }

    private void requireFreeLotNo(SiteRow site, String lotNo, Long lotId) {
        Integer taken = jdbc.queryForObject("SELECT count(*) FROM site.lots WHERE site_id = :site AND lower(lot_no) = lower(:lot) AND id <> :id",
                new MapSqlParameterSource("site", site.id()).addValue("lot", lotNo.trim()).addValue("id", lotId == null ? -1L : lotId),
                Integer.class);
        if (taken != null && taken > 0) {
            throw new ApiException(SiteLotErrorCode.DUPLICATE_LOT, lotNo.trim() + " is already registered on " + site.name(),
                    Map.of("field", "lotNumber"));
        }
    }

    private boolean hasPermitLinks(Long lotId) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM licence.permit_lots WHERE lot_id = :lot", new MapSqlParameterSource("lot", lotId),
                Integer.class);
        return n != null && n > 0;
    }

    private void linkPermit(String permitNo, Long siteId, Long lotId) {
        PermitRef permit = permits.byNumber(permitNo).orElseThrow(() -> new ApiException(SiteLotErrorCode.PERMIT_NOT_LINKABLE,
                "Felling permit " + permitNo + " was not found", Map.of("field", "permit")));
        if (!FellingPermitService.LINKABLE_STATUSES.contains(permit.status())) {
            throw new ApiException(SiteLotErrorCode.PERMIT_NOT_LINKABLE, "Felling permit " + permit.permitNo() + " is " + permit.status(),
                    Map.of("field", "permit"));
        }
        if (permit.siteId() != null && !permit.siteId().equals(siteId)) {
            throw new ApiException(SiteLotErrorCode.PERMIT_OTHER_SITE, "Felling permit " + permit.permitNo() + " covers another site",
                    Map.of("field", "permit"));
        }
        permits.addLot(permit.id(), siteId, lotId);
    }

    /** The site's area is the total of its open lots. */
    private void refreshSiteArea(Long siteId) {
        jdbc.update("""
                UPDATE site.sites SET area_ha = (SELECT COALESCE(sum(area_ha), 0) FROM site.lots WHERE site_id = :site AND status = 'OPEN')
                 WHERE id = :site""", new MapSqlParameterSource("site", siteId));
    }

    private static MapSqlParameterSource lotParams(SiteLotInput in) {
        String ownership = in.ownershipType().trim().toUpperCase(Locale.ROOT);
        if (!OWNERSHIP.contains(ownership)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown ownership type " + in.ownershipType());
        }
        return new MapSqlParameterSource("lotNo", in.lotNumber().trim()).addValue("area", in.area())
                .addValue("gn", blankToNull(in.gnDivision())).addValue("owner", in.owner().trim()).addValue("ownership", ownership)
                .addValue("notes", blankToNull(in.accessNotes())).addValue("lat", in.latitude()).addValue("lng", in.longitude());
    }

    private static String district(String value) {
        return DISTRICTS.stream().filter(d -> d.equalsIgnoreCase(value.trim())).findFirst()
                .orElseThrow(() -> new ApiException(SiteLotErrorCode.UNKNOWN_DISTRICT, "Unknown district " + value, Map.of("field", "district")));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ApiException notFound(Long id) {
        return new ApiException(PlatformErrorCode.NOT_FOUND, "Lot " + id + " was not found");
    }

    private static SiteLotView view(ResultSet rs) throws SQLException {
        Timestamp updated = rs.getTimestamp("updated_at");
        return new SiteLotView(String.valueOf(rs.getLong("id")), String.valueOf(rs.getLong("site_id")), rs.getString("site_code"),
                rs.getString("site_name"), rs.getString("lot_no"), rs.getString("district"), rs.getString("gn_division"),
                rs.getString("owner"), rs.getString("ownership"), scale(rs.getBigDecimal("area_ha")), rs.getString("permit_no"),
                rs.getString("access_notes"), scale(rs.getBigDecimal("latitude")), scale(rs.getBigDecimal("longitude")), rs.getString("status"),
                rs.getInt("tree_count"), rs.getString("closed_reason"), updated == null ? null : updated.toInstant(), rs.getLong("version"));
    }

    private static BigDecimal scale(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal plain = value.stripTrailingZeros();
        return plain.scale() < 0 ? plain.setScale(0) : plain;
    }
}
