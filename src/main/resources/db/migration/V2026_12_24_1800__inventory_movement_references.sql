-- FR-31 / FR-29: the screens keep a free-text reference (sales order, trip ...) on movements and reservations.
ALTER TABLE inventory.stock_movements ADD COLUMN reference_no text;
ALTER TABLE inventory.stock_reservations ADD COLUMN reference_no text;
