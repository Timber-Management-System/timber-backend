package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

/** The two movements of a transfer, and the item that now holds the moved stock. */
public record TransferView(String outMovementNo, String inMovementNo, Long sourceItemId, Long destinationItemId) {
}
