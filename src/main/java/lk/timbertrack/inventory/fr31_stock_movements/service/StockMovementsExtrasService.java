package lk.timbertrack.inventory.fr31_stock_movements.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lk.timbertrack.businessrules.br05_no_negative_stock.StockAvailabilityRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.TransferInput;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.TransferView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-31 transfer: one OUT and one IN movement in one transaction. Only free stock moves (BR-05). Moving all of an item
 * changes its location; moving part of it puts that part on an item "code@location".
 */
@Service
public class StockMovementsExtrasService {

    private record Item(String code, BigDecimal onHand, BigDecimal reserved, Long locationId) {
    }

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;
    private final AuditService audit;

    public StockMovementsExtrasService(JdbcTemplate jdbc, ReferenceGenerator references, AuditService audit) {
        this.jdbc = jdbc;
        this.references = references;
        this.audit = audit;
    }

    @Transactional
    public TransferView transfer(TransferInput in) {
        List<Item> found = jdbc.query("""
                SELECT item_code, on_hand_m3, reserved_m3, location_id FROM inventory.stock_items WHERE id = ? FOR UPDATE
                """, (rs, i) -> new Item(rs.getString("item_code"), rs.getBigDecimal("on_hand_m3"),
                        rs.getBigDecimal("reserved_m3"), rs.getObject("location_id", Long.class)), in.itemId());
        if (found.isEmpty()) {
            throw new NotFoundException("inventory.stock_items", in.itemId());
        }
        Item item = found.get(0);
        Integer location = jdbc.queryForObject("SELECT count(*) FROM inventory.locations WHERE id = ? AND active", Integer.class,
                in.toLocationId());
        if (location == null || location == 0) {
            throw new NotFoundException("inventory.locations", in.toLocationId());
        }
        if (in.toLocationId().equals(item.locationId())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The item is already at that location.");
        }
        StockAvailabilityRule.check(item.onHand(), item.reserved(), in.quantityM3());
        Long user = CurrentUser.idOrNull();
        long destination = in.itemId();
        if (in.quantityM3().compareTo(item.onHand()) == 0) {
            jdbc.update("""
                    UPDATE inventory.stock_items SET location_id = ?, version = version + 1, updated_at = now(), updated_by = ?
                     WHERE id = ?
                    """, in.toLocationId(), user, in.itemId());
        } else {
            jdbc.update("""
                    UPDATE inventory.stock_items SET on_hand_m3 = on_hand_m3 - ?, version = version + 1, updated_at = now(),
                           updated_by = ? WHERE id = ?
                    """, in.quantityM3(), user, in.itemId());
            String code = item.code().replaceAll("@\\d+$", "") + "@" + in.toLocationId();
            destination = jdbc.queryForObject("""
                    INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, size, length_m, location_id,
                           batch_no, on_hand_m3, unit_cost, status, created_by, updated_by)
                    SELECT ?, item_type, species_id, grade, size, length_m, ?, batch_no, ?, unit_cost, 'AVAILABLE', ?, ?
                      FROM inventory.stock_items WHERE id = ?
                    ON CONFLICT (item_code) DO UPDATE SET on_hand_m3 = inventory.stock_items.on_hand_m3 + EXCLUDED.on_hand_m3,
                           status = 'AVAILABLE', version = inventory.stock_items.version + 1, updated_at = now(),
                           updated_by = EXCLUDED.updated_by
                    RETURNING id
                    """, Long.class, code, in.toLocationId(), in.quantityM3(), user, user, in.itemId());
        }
        String out = movement(in, in.itemId(), item.locationId(), -1, user);
        String into = movement(in, destination, item.locationId(), 1, user);
        audit.record("TRANSFER", "inventory.stock_items", in.itemId(), Map.of("locationId", String.valueOf(item.locationId())), in);
        return new TransferView(out, into, in.itemId(), destination);
    }

    private String movement(TransferInput in, long itemId, Long from, int direction, Long user) {
        String no = references.next("MV");
        jdbc.update("""
                INSERT INTO inventory.stock_movements (movement_no, item_id, type, from_location_id, to_location_id, quantity_m3,
                       direction, reason, reference_type, status, posted_at, posted_by, created_by, updated_by)
                VALUES (?, ?, 'TRANSFER', ?, ?, ?, ?, ?, 'TRANSFER', 'POSTED', now(), ?, ?, ?)
                """, no, itemId, from, in.toLocationId(), in.quantityM3(), direction, in.reason().trim(), user, user, user);
        return no;
    }
}
