package lk.timbertrack.reporting.wr03_search.api.dto;

/** One match. type: PERMIT, TREE, LOG, TRIP, CUSTOMER, ORDER or INVOICE. href is the page that shows it. */
public record SearchHit(String type, String id, String label, String detail, String href) {
}
