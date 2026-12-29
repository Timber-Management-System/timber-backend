package lk.timbertrack.transport.fr21_delivery_notes.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteView;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteView.Line;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-21 Delivery notes as the pages print them (GET /transport/delivery-notes and GET .../{noteNo}). A note is made
 * by FR-20 when a trip is dispatched; this builds it from that trip and its logs, so nothing on it is typed in.
 */
@Service
public class DeliveryNotePageService {

    private static final Map<String, String> SORTS = Map.of("noteNo", "dn.note_no", "issuedDate", "dn.created_at", "tripCode", "tr.trip_no",
            "createdAt", "dn.created_at");

    private static final String FROM = """
              FROM transport.delivery_notes dn
              JOIN transport.trips tr ON tr.id = dn.trip_id
              LEFT JOIN transport.vehicles v ON v.id = tr.vehicle_id
              LEFT JOIN transport.drivers d ON d.id = tr.driver_id
              LEFT JOIN site.sites s ON s.id = tr.origin_site_id
              LEFT JOIN licence.transport_permits tp ON tp.id = tr.transport_permit_id
            """;

    private static final String COLUMNS = """
            SELECT dn.id, dn.note_no, dn.created_at, tr.id AS trip_id, tr.trip_no, tp.permit_no, v.reg_no,
                   COALESCE(d.full_name, d.driver_code) AS driver_name, COALESCE(s.name, s.site_code) AS origin, tr.destination
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public DeliveryNotePageService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Newest first. Filters: q (note, trip, permit, vehicle, driver), tripId. */
    @Transactional(readOnly = true)
    public PageResponse<DeliveryNoteView> list(PageQuery page, Map<String, String> params) {
        List<String> where = new ArrayList<>();
        where.add("true");
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (has(page.q())) {
            where.add("(dn.note_no ILIKE :q OR tr.trip_no ILIKE :q OR tp.permit_no ILIKE :q OR v.reg_no ILIKE :q OR d.full_name ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (has(params.get("tripId"))) {
            where.add("CAST(tr.id AS text) = :trip");
            p.addValue("trip", params.get("tripId").trim());
        }
        String condition = " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*)" + FROM + condition, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Head> heads = jdbc.query(COLUMNS + FROM + condition + " ORDER BY " + orderBy(page.sort()) + " LIMIT :limit OFFSET :offset", p,
                (rs, i) -> head(rs));
        return new PageResponse<>(views(heads), page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    /** One note by its number (DN-2026-000001) or its id. */
    @Transactional(readOnly = true)
    public DeliveryNoteView get(String noteNoOrId) {
        String key = noteNoOrId == null ? "" : noteNoOrId.trim();
        List<Head> heads = jdbc.query(COLUMNS + FROM + " WHERE upper(dn.note_no) = upper(:key) OR CAST(dn.id AS text) = :key",
                new MapSqlParameterSource("key", key), (rs, i) -> head(rs));
        if (heads.isEmpty()) {
            throw new ApiException(PlatformErrorCode.NOT_FOUND, "Delivery note " + key + " was not found");
        }
        return views(heads.subList(0, 1)).get(0);
    }

    private record Head(Long id, String noteNo, OffsetDateTime createdAt, Long tripId, String tripNo, String permitNo, String regNo,
            String driverName, String origin, String destination) {
    }

    private List<DeliveryNoteView> views(List<Head> heads) {
        if (heads.isEmpty()) {
            return List.of();
        }
        List<Long> trips = heads.stream().map(Head::tripId).distinct().toList();
        Map<Long, List<Line>> lines = new LinkedHashMap<>();
        Map<Long, TreeSet<String>> permits = new LinkedHashMap<>();
        jdbc.query("""
                SELECT tl.trip_id, l.log_no, t.tag_no, sp.common_name AS species, l.length_m, COALESCE(tl.volume_m3, l.volume_m3) AS volume_m3,
                       fp.permit_no
                  FROM transport.trip_logs tl
                  JOIN felling.logs l ON l.id = tl.log_id
                  JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                  LEFT JOIN site.trees t ON t.id = ft.tree_id
                  LEFT JOIN admin.species sp ON sp.id = COALESCE(l.species_id, ft.species_id)
                  LEFT JOIN licence.felling_permits fp ON fp.id = ft.permit_id
                 WHERE tl.trip_id IN (:trips) ORDER BY tl.trip_id, tl.id
                """, new MapSqlParameterSource("trips", trips), rs -> {
                    long trip = rs.getLong("trip_id");
                    List<Line> list = lines.computeIfAbsent(trip, k -> new ArrayList<>());
                    BigDecimal volume = rs.getBigDecimal("volume_m3");
                    list.add(new Line(list.size() + 1, rs.getString("log_no"), text(rs.getString("tag_no")), text(rs.getString("species")),
                            rs.getBigDecimal("length_m"), volume == null ? BigDecimal.ZERO.setScale(3) : volume.setScale(3, RoundingMode.HALF_UP)));
                    if (has(rs.getString("permit_no"))) {
                        permits.computeIfAbsent(trip, k -> new TreeSet<>()).add(rs.getString("permit_no"));
                    }
                });
        List<DeliveryNoteView> out = new ArrayList<>();
        for (Head h : heads) {
            List<Line> list = lines.getOrDefault(h.tripId(), List.of());
            BigDecimal total = list.stream().map(Line::volumeM3).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(3, RoundingMode.HALF_UP);
            String issued = h.createdAt() == null ? "" : h.createdAt().atZoneSameInstant(CompanyClock.ZONE).toLocalDate().toString();
            out.add(new DeliveryNoteView(h.noteNo(), String.valueOf(h.tripId()), h.tripNo(), issued, text(h.permitNo()), text(h.regNo()),
                    text(h.driverName()), text(h.origin()), text(h.destination()), List.copyOf(permits.getOrDefault(h.tripId(), new TreeSet<>())),
                    list, list.size(), total));
        }
        return out;
    }

    private static Head head(ResultSet rs) throws SQLException {
        return new Head(rs.getLong("id"), rs.getString("note_no"), rs.getObject("created_at", OffsetDateTime.class), rs.getLong("trip_id"),
                rs.getString("trip_no"), rs.getString("permit_no"), rs.getString("reg_no"), rs.getString("driver_name"), rs.getString("origin"),
                rs.getString("destination"));
    }

    private String orderBy(String sort) {
        if (!has(sort)) {
            return "dn.created_at DESC, dn.id DESC";
        }
        String[] parts = sort.split(",");
        String column = SORTS.get(parts[0].trim());
        if (column == null) {
            return "dn.created_at DESC, dn.id DESC";
        }
        boolean desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        return column + (desc ? " DESC" : " ASC") + ", dn.id DESC";
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    private static boolean has(String value) {
        return value != null && !value.isBlank();
    }
}
