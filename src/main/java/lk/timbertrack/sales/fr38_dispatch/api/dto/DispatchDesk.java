package lk.timbertrack.sales.fr38_dispatch.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Data of the FR-38 page: sales orders with what is left to send and their current delivery. */
public final class DispatchDesk {

    private DispatchDesk() {
    }

    public record Item(long lineId, String species, String grade, String size, BigDecimal orderM3, BigDecimal reservedM3,
            BigDecimal dispatchM3, BigDecimal unitPrice, BigDecimal discountPct) {
    }

    /** status PLANNED (not saved or scheduled), DISPATCHED (on the way) or DELIVERED. */
    public record Order(long orderId, String orderNo, String customerName, String address, String mobile,
            LocalDate deliveryDate, String status, String dispatchNo, String vehicle, String driver, String receivedBy,
            List<Item> items) {
    }

    public record View(List<Order> orders, List<String> vehicles) {
    }

    public record Line(long lineId, BigDecimal quantityM3) {
    }

    /** status is PLANNED, DISPATCHED or DELIVERED: saving moves the delivery to it. */
    public record Save(long orderId, LocalDate deliveryDate, String status, String vehicle, String driver,
            String receivedBy, List<Line> lines) {
    }
}
