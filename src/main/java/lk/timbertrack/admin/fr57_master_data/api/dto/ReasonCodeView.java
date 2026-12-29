package lk.timbertrack.admin.fr57_master_data.api.dto;

/** One reason (S-22.6). usedThisYear is null for lists whose records do not keep a code. */
public record ReasonCodeView(long id, String list, String code, String reason, boolean needsApproval, boolean needsPhoto,
        Integer usedThisYear, boolean active, long version) {
}
