package lk.timbertrack.licence.fr06_quota_tracking.api.dto;

/** The saved entry and the permit with its new used quota and version. */
public record RecordFellingResponse(FellingEntryView entry, QuotaPermitView permit) {
}
