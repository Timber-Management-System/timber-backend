package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

/**
 * Display names for an FR-18 record: its work order and site, and the people behind it.
 *
 * @param workOrderNo the FR-15 work order number, e.g. WO-2026-0041
 * @param siteCode    the site code of the work order's lot
 * @param siteName    "site name / lot no" of the work order's lot
 * @param recordedBy  who entered the record
 * @param editedBy    who last changed its details (BR-07: they may not approve it)
 * @param approvedBy  who approved it
 * @param voidedBy    who voided it
 */
public record FieldRecordNames(String workOrderNo, String siteCode, String siteName, String recordedBy, String editedBy,
        String approvedBy, String voidedBy) {
}
