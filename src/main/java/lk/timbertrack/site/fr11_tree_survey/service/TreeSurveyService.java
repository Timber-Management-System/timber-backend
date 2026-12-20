package lk.timbertrack.site.fr11_tree_survey.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesService;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesService.SpeciesRef;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.files.FileStorageService;
import lk.timbertrack.core.files.StoredFileResponse;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr10_site_lot.service.SiteLotService;
import lk.timbertrack.site.fr10_site_lot.service.SiteLotService.LotRef;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeFormOptions;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeImportResult;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeInput;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * FR-11 Tree survey (screen S-03.3). A surveyed tree waits for approval (FR-12), or is PROTECTED straight away when its
 * species is protected (BR-02). The standing volume is estimated from girth and height (BR-13 rounding). No delete (BR-09).
 */
@Service
public class TreeSurveyService {

    /** A tree as other modules need it (FR-12 approval, FR-13 protected species, FR-16 felled trees). */
    public record TreeRef(Long id, String treeId, Long lotId, Long speciesId, String species, boolean protectedSpecies, String status,
            BigDecimal volume) {
    }

    /** A stored photo and where its bytes are. */
    public record PhotoFile(StoredFileResponse meta, Path path) {
    }

    public static final String TABLE = "site.trees";
    /** Form factor of the standing-tree estimate: volume = basal area (from girth) x height x 0.5. */
    public static final BigDecimal FORM_FACTOR = new BigDecimal("0.5");
    public static final Set<String> STATUSES = Set.of("PENDING_APPROVAL", "APPROVED", "REJECTED", "PROTECTED", "FELLED");
    /** Approved and felled trees belong to FR-12 / FR-16 from then on. */
    private static final Set<String> EDITABLE = Set.of("PENDING_APPROVAL", "REJECTED", "PROTECTED");
    private static final int MAX_IMPORT_ROWS = 2000;
    private static final List<String> CSV_REQUIRED = List.of("site", "lot", "species", "girth_cm", "height_m", "latitude", "longitude");

    private static final String COLUMNS = """
            SELECT t.id, t.tag_no, t.lot_id, COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS site_lot, t.species_id,
                   sp.common_name AS species, t.is_protected, t.girth_cm, t.height_m, t.est_volume_m3, t.latitude, t.longitude,
                   t.photo_name, t.photo_file_id, t.notes, u.full_name AS surveyed_by_name, t.created_at, t.status, t.version
              FROM site.trees t
              JOIN site.lots lo ON lo.id = t.lot_id
              JOIN site.sites s ON s.id = lo.site_id
              LEFT JOIN admin.species sp ON sp.id = t.species_id
              LEFT JOIN auth.users u ON u.id = t.surveyed_by
            """;

    private record Measured(LotRef lot, SpeciesRef species, BigDecimal girth, BigDecimal height, BigDecimal latitude, BigDecimal longitude,
            String photo, String notes) {
    }

    private record Locked(Long id, String status, long version, Long photoFileId) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final SiteLotService lots;
    private final SpeciesService species;
    private final VolumeSettingService volumeSettings;
    private final FileStorageService files;

    public TreeSurveyService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, SiteLotService lots,
            SpeciesService species, VolumeSettingService volumeSettings, FileStorageService files) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.lots = lots;
        this.species = species;
        this.volumeSettings = volumeSettings;
        this.files = files;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** S-03.3 register. Filters: q (tag, species, site/lot), siteLotId, species, status, surveyedBy (name). */
    @Transactional(readOnly = true)
    public PageResponse<TreeView> list(PageQuery page, Long siteLotId, String speciesName, String status, String surveyedBy) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(t.tag_no ILIKE :q OR sp.common_name ILIKE :q OR s.name ILIKE :q OR lo.lot_no ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (siteLotId != null) {
            where.add("t.lot_id = :lot");
            p.addValue("lot", siteLotId);
        }
        if (speciesName != null && !speciesName.isBlank()) {
            where.add("(lower(sp.common_name) = lower(:species) OR lower(sp.code) = lower(:species))");
            p.addValue("species", speciesName.trim());
        }
        if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            if (!STATUSES.contains(s)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown status " + status);
            }
            where.add("t.status = :status");
            p.addValue("status", s);
        }
        if (surveyedBy != null && !surveyedBy.isBlank()) {
            where.add("lower(u.full_name) = lower(:by)");
            p.addValue("by", surveyedBy.trim());
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("""
                SELECT count(*) FROM site.trees t
                  JOIN site.lots lo ON lo.id = t.lot_id
                  JOIN site.sites s ON s.id = lo.site_id
                  LEFT JOIN admin.species sp ON sp.id = t.species_id
                  LEFT JOIN auth.users u ON u.id = t.surveyed_by""" + filter, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<TreeView> items = jdbc.query(COLUMNS + filter + " ORDER BY t.created_at DESC, t.id DESC LIMIT :limit OFFSET :offset", p,
                (rs, i) -> view(rs));
        return new PageResponse<>(items, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public TreeView get(Long id) {
        return find(id).orElseThrow(() -> notFound(id));
    }

    @Transactional(readOnly = true)
    public TreeFormOptions formOptions() {
        return new TreeFormOptions(
                species.activeRefs().stream().map(s -> new TreeFormOptions.SpeciesOption(s.code(), s.name(), s.protectedSpecies())).toList(),
                lots.openLots().stream().map(l -> new TreeFormOptions.LotOption(String.valueOf(l.id()), l.siteName() + " / " + l.lotNo())).toList(),
                FORM_FACTOR, volumeSettings.current().roundingScale());
    }

    /** The tree's photo file (404 when none was uploaded). */
    @Transactional(readOnly = true)
    public PhotoFile photo(Long id) {
        TreeView tree = get(id);
        if (tree.photoFileId() == null) {
            throw new ApiException(PlatformErrorCode.NOT_FOUND, "Tree " + tree.treeId() + " has no photo");
        }
        Long fileId = Long.valueOf(tree.photoFileId());
        return new PhotoFile(files.get(fileId), files.path(fileId));
    }

    // ---- changes ------------------------------------------------------------------------------------------------

    @Transactional
    public TreeView create(TreeInput in) {
        Measured m = measure(in.siteLotId(), in.species(), in.girth(), in.height(), in.latitude(), in.longitude(), in.photo(), in.notes());
        Long id = insert(m);
        TreeView out = get(id);
        audit.record("CREATE", TABLE, id, null, out);
        return out;
    }

    /** Pending, rejected and protected trees can be corrected; a rejected tree goes back for approval. */
    @Transactional
    public TreeView update(Long id, TreeInput in) {
        Locked row = lock(id);
        if (!EDITABLE.contains(row.status())) {
            throw new ApiException(TreeErrorCode.NOT_EDITABLE, "A tree that is " + row.status() + " can't be edited");
        }
        if (in.version() != null && in.version() != row.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This tree was changed by someone else. Reload it and try again.");
        }
        TreeView before = get(id);
        Measured m = measure(in.siteLotId(), in.species(), in.girth(), in.height(), in.latitude(), in.longitude(), in.photo(), in.notes());
        jdbc.update("""
                UPDATE site.trees SET lot_id = :lot, species_id = :species, girth_cm = :girth, height_m = :height, est_volume_m3 = :volume,
                       latitude = :lat, longitude = :lng, is_protected = :protected, status = :status, photo_name = :photo, notes = :notes,
                       version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", params(m).addValue("id", id).addValue("me", CurrentUser.idOrNull()));
        TreeView after = get(id);
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    /** Attaches the photo of a tree (PNG, JPEG or WEBP). Uploading again replaces the photo; the old file is kept. */
    @Transactional
    public TreeView uploadPhoto(Long id, MultipartFile file) {
        Locked row = lock(id);
        StoredFileResponse stored;
        try {
            stored = files.store(file);
        } catch (IOException e) {
            throw new ApiException(PlatformErrorCode.INTERNAL_ERROR, "The photo could not be stored");
        }
        if (!stored.contentType().startsWith("image/")) {
            throw new ApiException(PlatformErrorCode.FILE_TYPE_NOT_ALLOWED, "A tree photo must be a PNG, JPEG or WEBP image");
        }
        jdbc.update("""
                UPDATE site.trees SET photo_file_id = :file, photo_name = :name, version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", new MapSqlParameterSource("file", stored.id()).addValue("name", stored.originalName())
                .addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        audit.record("PHOTO", TABLE, id, row.photoFileId() == null ? null : Map.of("photoFileId", row.photoFileId()),
                Map.of("photoFileId", stored.id(), "photo", stored.originalName()));
        return get(id);
    }

    /**
     * Saves a survey CSV in one go. Columns (header row, any order): site, lot, species, girth_cm, height_m, latitude,
     * longitude, and optional notes and photo. If any row is wrong nothing is saved and every problem is listed.
     */
    @Transactional
    public TreeImportResult importCsv(MultipartFile file) {
        String text;
        try {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The file could not be read");
        }
        if (text.startsWith("﻿")) {
            text = text.substring(1);
        }
        List<String> lines = text.lines().filter(l -> !l.isBlank()).toList();
        if (lines.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The file is empty");
        }
        if (lines.size() - 1 > MAX_IMPORT_ROWS) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A file can hold at most " + MAX_IMPORT_ROWS + " trees");
        }
        Map<String, Integer> header = new HashMap<>();
        List<String> names = csvLine(lines.get(0));
        for (int i = 0; i < names.size(); i++) {
            header.put(names.get(i).trim().toLowerCase(Locale.ROOT), i);
        }
        List<String> missing = CSV_REQUIRED.stream().filter(c -> !header.containsKey(c)).toList();
        if (!missing.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Missing columns: " + String.join(", ", missing));
        }
        List<Measured> rows = new ArrayList<>();
        List<Map<String, Object>> errors = new ArrayList<>();
        for (int n = 1; n < lines.size(); n++) {
            List<String> cells = csvLine(lines.get(n));
            try {
                LotRef lot = lots.findLot(cell(cells, header, "site"), cell(cells, header, "lot")).orElseThrow(() -> new ApiException(
                        TreeErrorCode.UNKNOWN_LOT, "lot " + cell(cells, header, "lot") + " of site " + cell(cells, header, "site") + " was not found"));
                rows.add(measure(lot.id(), cell(cells, header, "species"), number(cells, header, "girth_cm"), number(cells, header, "height_m"),
                        number(cells, header, "latitude"), number(cells, header, "longitude"), cell(cells, header, "photo"),
                        cell(cells, header, "notes")));
            } catch (ApiException e) {
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("row", n + 1);
                error.put("message", e.getMessage());
                errors.add(error);
            }
        }
        if (!errors.isEmpty()) {
            throw new ApiException(TreeErrorCode.IMPORT_FAILED, errors.size() + " row(s) have problems. Nothing was saved.",
                    Map.of("errors", errors));
        }
        List<String> tags = new ArrayList<>();
        for (Measured m : rows) {
            Long id = insert(m);
            TreeView created = get(id);
            audit.record("CREATE", TABLE, id, null, created);
            tags.add(created.treeId());
        }
        audit.record("IMPORT", TABLE, null, null, Map.of("file", String.valueOf(file.getOriginalFilename()), "trees", tags.size()));
        return new TreeImportResult(tags.size(), tags);
    }

    // ---- for other modules --------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<TreeRef> ref(Long id) {
        return find(id).map(v -> new TreeRef(Long.valueOf(v.id()), v.treeId(), Long.valueOf(v.siteLotId()), speciesIdOf(Long.valueOf(v.id())),
                v.species(), v.protectedSpecies(), v.status(), v.volume()));
    }

    /** FR-13: the trees of one species that are in one of the given statuses, oldest first. */
    @Transactional(readOnly = true)
    public List<Long> treeIdsOfSpecies(Long speciesId, Set<String> statuses) {
        return jdbc.queryForList("SELECT id FROM site.trees WHERE species_id = :species AND status IN (:statuses) ORDER BY id",
                new MapSqlParameterSource("species", speciesId).addValue("statuses", statuses), Long.class);
    }

    /**
     * FR-12 (approve, reject), FR-13 (protect) and FR-16 (felled, and back when a felling record is voided) move a tree
     * from one status to the next. The caller checks its own rules first (BR-02, BR-07); this checks the move is allowed
     * from the current status and writes the audit entry.
     */
    @Transactional
    public TreeRef changeStatus(Long id, Set<String> from, String to, String action, Map<String, Object> details) {
        if (!STATUSES.contains(to)) {
            throw new IllegalArgumentException("Unknown tree status " + to);
        }
        Locked row = lock(id);
        if (!from.contains(row.status())) {
            throw new ApiException(TreeErrorCode.STATUS_CHANGE_NOT_ALLOWED, "A tree that is " + row.status() + " can't become " + to);
        }
        jdbc.update("UPDATE site.trees SET status = :to, version = version + 1, updated_at = now(), updated_by = :me WHERE id = :id",
                new MapSqlParameterSource("to", to).addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        Map<String, Object> after = new LinkedHashMap<>(details == null ? Map.of() : details);
        after.put("status", to);
        audit.record(action, TABLE, id, Map.of("status", row.status()), after);
        return ref(id).orElseThrow();
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private Measured measure(Long lotId, String speciesName, BigDecimal girth, BigDecimal height, BigDecimal lat, BigDecimal lng,
            String photo, String notes) {
        LotRef lot = lots.lotRef(lotId).orElseThrow(() -> new ApiException(TreeErrorCode.UNKNOWN_LOT, "Lot " + lotId + " was not found",
                Map.of("field", "siteLotId")));
        if ("CLOSED".equals(lot.status())) {
            throw new ApiException(TreeErrorCode.LOT_CLOSED, lot.siteName() + " / " + lot.lotNo() + " is closed", Map.of("field", "siteLotId"));
        }
        SpeciesRef sp = species.find(speciesName).filter(SpeciesRef::active).orElseThrow(() -> new ApiException(TreeErrorCode.UNKNOWN_SPECIES,
                "Unknown species " + speciesName, Map.of("field", "species")));
        if (girth == null || girth.signum() <= 0 || height == null || height.signum() <= 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Girth and height must be more than 0");
        }
        if (lat == null || lng == null || lat.abs().compareTo(BigDecimal.valueOf(90)) > 0 || lng.abs().compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Latitude must be -90 to 90 and longitude -180 to 180");
        }
        return new Measured(lot, sp, girth, height, lat, lng, blankToNull(photo), blankToNull(notes));
    }

    private Long insert(Measured m) {
        Long me = CurrentUser.idOrNull();
        return jdbc.queryForObject("""
                INSERT INTO site.trees (tag_no, lot_id, species_id, girth_cm, height_m, est_volume_m3, latitude, longitude, is_protected,
                                        status, surveyed_on, surveyed_by, photo_name, notes, created_by, updated_by)
                VALUES (:tag, :lot, :species, :girth, :height, :volume, :lat, :lng, :protected, :status, :today, :me, :photo, :notes, :me, :me)
                RETURNING id""", params(m).addValue("tag", references.next("TREE")).addValue("today", CompanyClock.today()).addValue("me", me),
                Long.class);
    }

    /** BR-02: a protected species is saved as PROTECTED (blocked from felling); others wait for approval (FR-12). */
    private MapSqlParameterSource params(Measured m) {
        return new MapSqlParameterSource("lot", m.lot().id()).addValue("species", m.species().id()).addValue("girth", m.girth())
                .addValue("height", m.height()).addValue("volume", estimate(m.girth(), m.height())).addValue("lat", m.latitude())
                .addValue("lng", m.longitude()).addValue("protected", m.species().protectedSpecies())
                .addValue("status", m.species().protectedSpecies() ? "PROTECTED" : "PENDING_APPROVAL")
                .addValue("photo", m.photo()).addValue("notes", m.notes());
    }

    /** BR-13: basal area from the girth x height x form factor, rounded the approved way. */
    BigDecimal estimate(BigDecimal girthCm, BigDecimal heightM) {
        int scale = volumeSettings.current().roundingScale();
        BigDecimal cylinder = VolumeCalculator.volumeM3(VolumeCalculator.Formula.HUBER, heightM, null,
                VolumeCalculator.diameterFromGirth(girthCm), null, scale + 4);
        return cylinder.multiply(FORM_FACTOR).setScale(scale, RoundingMode.HALF_UP);
    }

    private Optional<TreeView> find(Long id) {
        return jdbc.query(COLUMNS + " WHERE t.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs)).stream().findFirst();
    }

    private Long speciesIdOf(Long id) {
        return jdbc.queryForObject("SELECT species_id FROM site.trees WHERE id = :id", new MapSqlParameterSource("id", id), Long.class);
    }

    private Locked lock(Long id) {
        return jdbc.query("SELECT id, status, version, photo_file_id FROM site.trees WHERE id = :id FOR UPDATE",
                new MapSqlParameterSource("id", id),
                (rs, i) -> new Locked(rs.getLong("id"), rs.getString("status"), rs.getLong("version"), rs.getObject("photo_file_id", Long.class)))
                .stream().findFirst().orElseThrow(() -> notFound(id));
    }

    private static String cell(List<String> cells, Map<String, Integer> header, String name) {
        Integer i = header.get(name);
        return i == null || i >= cells.size() ? null : blankToNull(cells.get(i));
    }

    private static BigDecimal number(List<String> cells, Map<String, Integer> header, String name) {
        String value = cell(cells, header, name);
        if (value == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, name + " is empty");
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, name + " is not a number: " + value);
        }
    }

    /** One CSV line: commas separate cells, double quotes wrap cells that hold commas ("" is a quote). */
    static List<String> csvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        cells.add(cell.toString());
        return cells;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ApiException notFound(Long id) {
        return new ApiException(PlatformErrorCode.NOT_FOUND, "Tree " + id + " was not found");
    }

    private static BigDecimal plain(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    private static TreeView view(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Long photoFile = rs.getObject("photo_file_id", Long.class);
        return new TreeView(String.valueOf(rs.getLong("id")), rs.getString("tag_no"), String.valueOf(rs.getLong("lot_id")),
                rs.getString("site_lot"), rs.getString("species"), rs.getBoolean("is_protected"), plain(rs.getBigDecimal("girth_cm")),
                plain(rs.getBigDecimal("height_m")), plain(rs.getBigDecimal("est_volume_m3")), plain(rs.getBigDecimal("latitude")),
                plain(rs.getBigDecimal("longitude")), rs.getString("photo_name"), photoFile == null ? null : String.valueOf(photoFile),
                rs.getString("notes"), rs.getString("surveyed_by_name"), created == null ? null : created.toInstant(), rs.getString("status"),
                rs.getLong("version"));
    }
}
