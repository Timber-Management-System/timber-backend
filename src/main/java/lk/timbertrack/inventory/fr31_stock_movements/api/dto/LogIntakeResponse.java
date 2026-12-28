package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

/** How many logs of a confirmed receipt are in yard stock. */
public record LogIntakeResponse(Long receiptId, String receiptNo, int logs, int inStock) {
}
