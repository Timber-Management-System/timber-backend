package lk.timbertrack.transport.fr20_trips.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * The drop-downs of the create trip page (frontend TripFormOptions). serviceUpToDate = the vehicle is ACTIVE, its
 * insurance and revenue licence are in date and no service is overdue. availableLogs = tagged logs not on an open trip.
 * nextTripCode / nextDeliveryNoteNo are a preview: the numbers are given when the trip is saved.
 */
public record TripFormOptionsView(
        List<Vehicle> vehicles,
        List<Driver> drivers,
        List<String> origins,
        List<String> destinations,
        List<TripView.TripLogView> availableLogs,
        String nextTripCode,
        String nextDeliveryNoteNo) {

    /** capacityTons is the fleet page's tons; vehicles recorded without it fall back to the register's m³. */
    public record Vehicle(String id, String regNo, BigDecimal capacityTons, boolean serviceUpToDate) {
    }

    /** licenceExpiry: YYYY-MM-DD, empty when not recorded. */
    public record Driver(String id, String fullName, String licenceExpiry) {
    }
}
