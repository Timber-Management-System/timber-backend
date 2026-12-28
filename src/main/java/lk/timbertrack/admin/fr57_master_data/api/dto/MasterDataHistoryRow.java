package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.time.Instant;
import java.util.List;

/** One audit entry of a master data list (FR-57.4). */
public record MasterDataHistoryRow(long id, Instant at, String by, String action, String list, String record,
        List<MasterDataChange.Difference> differences) {
}
