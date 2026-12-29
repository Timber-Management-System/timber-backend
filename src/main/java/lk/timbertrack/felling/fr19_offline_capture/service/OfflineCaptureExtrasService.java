package lk.timbertrack.felling.fr19_offline_capture.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.OfflineReferenceResponse;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.SyncRequest;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.SyncResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-19 Offline field capture (WR-05): the reference data the phone takes offline, and the sync of what it captured.
 * The reference data is read-only SQL over the licence, site and admin tables (docs/16-developer-guide.md recipe 6.7).
 */
@Service
public class OfflineCaptureExtrasService {

    private static final String PERMITS = """
            SELECT p.id, p.permit_no, p.site_id, p.valid_from, p.expires_on, p.quota_type, p.quota_trees, p.total_quota_m3,
                   GREATEST(COALESCE(p.total_quota_m3, 0) - (SELECT COALESCE(sum(e.volume_m3), 0) FROM licence.felling_entries e
                                                             WHERE e.permit_id = p.id AND e.status = 'APPROVED'), 0) AS quota_left_m3
              FROM licence.felling_permits p
             WHERE p.status = 'ACTIVE'
               AND (p.valid_from IS NULL OR p.valid_from <= :today)
               AND (p.expires_on IS NULL OR p.expires_on >= :today)
               AND (CAST(:siteId AS bigint) IS NULL OR p.site_id = :siteId)
             ORDER BY p.permit_no, p.id""";

    private static final String PERMIT_LOTS = """
            SELECT pl.permit_id, lo.id, lo.lot_no, lo.site_id, s.site_code, s.name AS site_name, lo.latitude, lo.longitude
              FROM licence.permit_lots pl
              JOIN site.lots lo ON lo.id = pl.lot_id
              JOIN site.sites s ON s.id = lo.site_id
             WHERE pl.permit_id IN (:permitIds) AND lo.status = 'OPEN'
             ORDER BY lo.id""";

    private static final String TREES = """
            SELECT t.id, t.tag_no, t.lot_id, t.species_id, t.est_volume_m3, t.latitude, t.longitude,
                   (t.is_protected OR COALESCE(sp.is_protected, false)) AS is_protected
              FROM site.trees t
              LEFT JOIN admin.species sp ON sp.id = t.species_id
             WHERE t.lot_id IN (:lotIds) AND t.status = 'APPROVED'
             ORDER BY t.lot_id, t.tag_no, t.id""";

    private static final String SPECIES = """
            SELECT id, code, common_name, is_protected, allowed_grades::text AS allowed_grades, name_si, name_ta
              FROM admin.species WHERE active ORDER BY lower(common_name), id""";

    private static final String VOLUME_SETTINGS = """
            SELECT formula, bark_allowance_pct, rounding_scale, bark_basis, volume_unit, diameter_unit, effective_from
              FROM admin.volume_settings
             WHERE status = 'APPROVED' AND effective_from <= :today
             ORDER BY effective_from DESC, id DESC LIMIT 1""";

    private final NamedParameterJdbcTemplate jdbc;
    private final SettingsService settings;
    private final ObjectMapper json;
    private final OfflineSyncService syncService;

    public OfflineCaptureExtrasService(NamedParameterJdbcTemplate jdbc, SettingsService settings, ObjectMapper json,
            OfflineSyncService syncService) {
        this.jdbc = jdbc;
        this.settings = settings;
        this.json = json;
        this.syncService = syncService;
    }

    /**
     * GET /field-capture/reference
     * Everything the phone needs offline: active permits, their open lots, approved trees, species and volume settings.
     * Optional filter: siteId (only that site's permits, lots and trees).
     */
    @Transactional(readOnly = true)
    public OfflineReferenceResponse reference(Map<String, String> params) {
        LocalDate today = CompanyClock.today();
        MapSqlParameterSource p = new MapSqlParameterSource("today", today).addValue("siteId", siteId(params));

        List<OfflineReferenceResponse.Permit> permits = new ArrayList<>();
        Map<Long, List<Long>> lotIdsByPermit = new LinkedHashMap<>();
        List<Map<String, Object>> permitRows = jdbc.queryForList(PERMITS, p);
        Map<Long, OfflineReferenceResponse.Lot> lots = new LinkedHashMap<>();
        if (!permitRows.isEmpty()) {
            p.addValue("permitIds", permitRows.stream().map(r -> ((Number) r.get("id")).longValue()).toList());
            jdbc.query(PERMIT_LOTS, p, rs -> {
                long lotId = rs.getLong("id");
                lotIdsByPermit.computeIfAbsent(rs.getLong("permit_id"), k -> new ArrayList<>()).add(lotId);
                lots.putIfAbsent(lotId, new OfflineReferenceResponse.Lot(lotId, rs.getString("lot_no"), rs.getLong("site_id"),
                        rs.getString("site_code"), rs.getString("site_name"), rs.getBigDecimal("latitude"), rs.getBigDecimal("longitude")));
            });
        }
        for (Map<String, Object> r : permitRows) {
            Long id = ((Number) r.get("id")).longValue();
            permits.add(new OfflineReferenceResponse.Permit(id, (String) r.get("permit_no"), toLong(r.get("site_id")),
                    toDate(r.get("valid_from")), toDate(r.get("expires_on")), (String) r.get("quota_type"),
                    r.get("quota_trees") == null ? null : ((Number) r.get("quota_trees")).intValue(), (BigDecimal) r.get("total_quota_m3"),
                    lotIdsByPermit.getOrDefault(id, List.of()), (BigDecimal) r.get("quota_left_m3")));
        }

        List<OfflineReferenceResponse.Tree> trees = lots.isEmpty() ? List.of()
                : jdbc.query(TREES, new MapSqlParameterSource("lotIds", List.copyOf(lots.keySet())),
                        (rs, i) -> new OfflineReferenceResponse.Tree(rs.getLong("id"), rs.getString("tag_no"), rs.getLong("lot_id"),
                                (Long) rs.getObject("species_id", Long.class), rs.getBigDecimal("est_volume_m3"),
                                rs.getBigDecimal("latitude"), rs.getBigDecimal("longitude"), rs.getBoolean("is_protected")));

        List<OfflineReferenceResponse.Species> species = jdbc.query(SPECIES, (rs, i) -> new OfflineReferenceResponse.Species(
                rs.getLong("id"), rs.getString("code"), rs.getString("common_name"), rs.getBoolean("is_protected"),
                grades(rs.getString("allowed_grades")), rs.getString("name_si"), rs.getString("name_ta")));

        OfflineReferenceResponse.VolumeSettings volume = jdbc.query(VOLUME_SETTINGS, p, (rs, i) -> new OfflineReferenceResponse.VolumeSettings(
                rs.getString("formula"), rs.getBigDecimal("bark_allowance_pct"), (Integer) rs.getObject("rounding_scale", Integer.class),
                rs.getString("bark_basis"), rs.getString("volume_unit"), rs.getString("diameter_unit"),
                rs.getObject("effective_from", LocalDate.class))).stream().findFirst().orElse(null);

        return new OfflineReferenceResponse(Instant.now(), today, settings.entryDeadlineDays(), permits, List.copyOf(lots.values()),
                trees, species, volume);
    }

    /**
     * POST /field-capture/sync
     * Receive a batch of offline entries. Idempotent by client_uuid; each entry is applied with the FR-16 / FR-17
     * services (BR-01, BR-03, BR-10 run there). See {@link OfflineSyncService}.
     */
    public SyncResponse sync(SyncRequest body) {
        return syncService.sync(body);
    }

    private static Long siteId(Map<String, String> params) {
        String raw = params == null ? null : params.get("siteId");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "siteId must be a number");
        }
    }

    private List<String> grades(String text) {
        if (text == null) {
            return List.of();
        }
        try {
            return json.readValue(text, new TypeReference<List<String>>() { });
        } catch (Exception e) {
            return List.of();
        }
    }

    private static Long toLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static LocalDate toDate(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Date d ? d.toLocalDate() : (LocalDate) value;
    }
}
