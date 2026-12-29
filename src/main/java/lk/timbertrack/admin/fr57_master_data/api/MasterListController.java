package lk.timbertrack.admin.fr57_master_data.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.admin.fr57_master_data.api.dto.MasterDataChange;
import lk.timbertrack.admin.fr57_master_data.api.dto.MasterDataHistoryRow;
import lk.timbertrack.admin.fr57_master_data.api.dto.ProductSizeInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.ProductSizeView;
import lk.timbertrack.admin.fr57_master_data.api.dto.ReasonCodeInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.ReasonCodeView;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesImportRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesImportResult;
import lk.timbertrack.admin.fr57_master_data.api.dto.UnitInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.UnitView;
import lk.timbertrack.admin.fr57_master_data.service.MasterDataChangeService;
import lk.timbertrack.admin.fr57_master_data.service.ProductSizeService;
import lk.timbertrack.admin.fr57_master_data.service.ReasonCodeService;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesImportService;
import lk.timbertrack.admin.fr57_master_data.service.UnitService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-57 units (S-12.8), product sizes (S-22.5), reason codes (S-22.6), species import (S-22.7) and the change history
 * (S-22.8). Signed-in users may read the lists. No delete (BR-09).
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/master-data")
@Tag(name = "FR-57 Master data")
public class MasterListController {

    private final UnitService units;
    private final ProductSizeService sizes;
    private final ReasonCodeService reasons;
    private final SpeciesImportService imports;
    private final MasterDataChangeService changes;

    public MasterListController(UnitService units, ProductSizeService sizes, ReasonCodeService reasons,
            SpeciesImportService imports, MasterDataChangeService changes) {
        this.units = units;
        this.sizes = sizes;
        this.reasons = reasons;
        this.imports = imports;
        this.changes = changes;
    }

    @GetMapping("/units")
    @Operation(summary = "Units of measure")
    public List<UnitView> units() {
        return units.list();
    }

    @PostMapping("/units")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Add a unit", description = "409 DUPLICATE_CODE.")
    public UnitView addUnit(@Validated @RequestBody UnitInput body) {
        return units.create(body);
    }

    @PutMapping("/units/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Edit, deactivate or reactivate a unit", description = "409 UNIT_IN_USE when product sizes are sold in it.")
    public UnitView updateUnit(@PathVariable long id, @Validated @RequestBody UnitInput body) {
        return units.update(id, body);
    }

    @GetMapping("/product-sizes")
    @Operation(summary = "Products and standard sizes, with the volume of one piece")
    public List<ProductSizeView> productSizes() {
        return sizes.list();
    }

    @PostMapping("/product-sizes")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Add a standard size", description = "409 DUPLICATE_CODE.")
    public ProductSizeView addSize(@Validated @RequestBody ProductSizeInput body) {
        return sizes.create(body);
    }

    @PutMapping("/product-sizes/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Edit, deactivate or reactivate a size")
    public ProductSizeView updateSize(@PathVariable long id, @Validated @RequestBody ProductSizeInput body) {
        return sizes.update(id, body);
    }

    @GetMapping("/reason-codes")
    @Operation(summary = "Every reason list, with this year's use where records keep the code")
    public List<ReasonCodeView> reasonCodes() {
        return reasons.list();
    }

    @PostMapping("/reason-codes")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Add a reason code", description = "409 DUPLICATE_CODE.")
    public ReasonCodeView addReason(@Validated @RequestBody ReasonCodeInput body) {
        return reasons.create(body);
    }

    @PutMapping("/reason-codes/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Edit, deactivate or reactivate a reason code")
    public ReasonCodeView updateReason(@PathVariable long id, @Validated @RequestBody ReasonCodeInput body) {
        return reasons.update(id, body);
    }

    @PostMapping("/species-import")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Check or import species rows", description = "dryRun=true only reports each row; nothing existing is changed.")
    public SpeciesImportResult importSpecies(@Validated @RequestBody SpeciesImportRequest body) {
        return imports.run(body);
    }

    @GetMapping("/changes/pending")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Tax rates and grade rules waiting for a second person (BR-07)")
    public List<MasterDataChange> pending() {
        return changes.pending();
    }

    @GetMapping("/changes/history")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Audit entries of the master data lists, newest first")
    public List<MasterDataHistoryRow> history(@RequestParam(defaultValue = "200") int limit) {
        return changes.history(limit);
    }
}
