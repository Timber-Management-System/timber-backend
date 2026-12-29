package lk.timbertrack.admin.fr57_master_data.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.admin.fr57_master_data.api.dto.ProtectedRegisterRow;
import lk.timbertrack.admin.fr57_master_data.service.ProtectedRegisterService;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-57.3 protected species register (S-22.3). Read only: entries are added and changed through FR-13. */
@RestController
@RequestMapping(ApiPaths.V1 + "/master-data/protected-species")
@Tag(name = "FR-57 Master data")
public class ProtectedRegisterController {

    private final ProtectedRegisterService service;

    public ProtectedRegisterController(ProtectedRegisterService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "The register with legal reference, date, approver and refused attempts")
    public List<ProtectedRegisterRow> list() {
        return service.list();
    }
}
