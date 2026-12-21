package lk.timbertrack.transport.fr21_delivery_notes.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * A delivery note as the FR-21 pages print it (frontend DeliveryNote). It is made when a trip is dispatched (FR-20)
 * and everything on it comes from that trip: vehicle, driver, origin, destination, the transport permit, the felling
 * permits the logs were cut under, and one line per log. issuedDate is YYYY-MM-DD.
 */
public record DeliveryNoteView(
        String noteNo,
        String tripId,
        String tripCode,
        String issuedDate,
        String permitRef,
        String vehicleNo,
        String driverName,
        String originSite,
        String destinationMill,
        List<String> fellingPermits,
        List<Line> lines,
        int totalLogs,
        BigDecimal totalVolumeM3) {

    /** position: the 1-based row number printed on the note. */
    public record Line(int position, String logId, String treeId, String species, BigDecimal lengthM, BigDecimal volumeM3) {
    }
}
