package lk.timbertrack.admin.fr57_master_data.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.admin.fr57_master_data.api.dto.ReasonRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesSummaryResponse;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesView;
import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingsInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingsView;
import lk.timbertrack.admin.fr57_master_data.service.SpeciesService;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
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
 * FR-57 Master data: species (S-22.1, S-22.2) and volume settings (S-12.4). Species are addressed by code.
 * Every signed-in user may read master data (SDD 10.3); changes need USERS_SETTINGS rights. No delete (BR-09).
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/master-data")
@Tag(name = "FR-57 Master data")
public class MasterDataController {

    private final SpeciesService species;
    private final VolumeSettingService volume;

    public MasterDataController(SpeciesService species, VolumeSettingService volume) {
        this.species = species;
        this.volume = volume;
    }

    @GetMapping("/species")
    @Operation(summary = "List species", description = "Filters: q, status=all|active|inactive, protection=all|protected|other. "
            + "Paging: page (1-based), pageSize (max 100).")
    public PageResponse<SpeciesView> list(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String q, @RequestParam(required = false) String status,
            @RequestParam(required = false) String protection) {
        return species.list(new PageQuery(page, pageSize, null, q), status, protection);
    }

    @GetMapping("/species/summary")
    @Operation(summary = "Active species and how many are protected (hub card)")
    public SpeciesSummaryResponse summary() {
        return species.summary();
    }

    @GetMapping("/species/{code}")
    @Operation(summary = "One species with where it is used (FR-57.2)")
    public SpeciesView get(@PathVariable String code) {
        return species.get(code);
    }

    @PostMapping("/species")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Add a species", description = "409 DUPLICATE_CODE when the code exists (also deactivated ones).")
    public SpeciesView create(@Validated @RequestBody SpeciesInput body) {
        return species.create(body);
    }

    @PutMapping("/species/{code}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Edit a species (not its code)")
    public SpeciesView update(@PathVariable String code, @Validated @RequestBody SpeciesInput body) {
        return species.update(code, body);
    }

    @PostMapping("/species/{code}/deactivate")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Deactivate a species with a reason", description = "409 SPECIES_IN_USE while open permits or stock use it.")
    public SpeciesView deactivate(@PathVariable String code, @Validated @RequestBody ReasonRequest body) {
        return species.deactivate(code, body.reason());
    }

    @PostMapping("/species/{code}/reactivate")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Reactivate a species")
    public SpeciesView reactivate(@PathVariable String code) {
        return species.reactivate(code);
    }

    @GetMapping("/volume-settings")
    @Operation(summary = "The volume method, bark basis and units every module uses (BR-13, BR-15)")
    public VolumeSettingsView volumeSettings() {
        return volume.get();
    }

    @PutMapping("/volume-settings")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.APPROVE)
    @Operation(summary = "Save the volume settings", description = "409 VOLUME_SETTINGS_LOCKED when the method, bark basis or "
            + "diameter unit changes after the first log was recorded.")
    public VolumeSettingsView saveVolumeSettings(@Validated @RequestBody VolumeSettingsInput body) {
        return volume.save(body);
    }
}
