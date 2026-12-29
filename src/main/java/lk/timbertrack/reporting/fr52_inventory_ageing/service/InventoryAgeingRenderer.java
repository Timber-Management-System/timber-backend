package lk.timbertrack.reporting.fr52_inventory_ageing.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.reporting.common.service.ReportExport;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.common.service.ReportTable;
import lk.timbertrack.reporting.fr52_inventory_ageing.api.dto.InventoryAgeingResponse;
import lk.timbertrack.reporting.fr52_inventory_ageing.api.dto.InventoryAgeingRow;
import org.springframework.stereotype.Component;

/** FR-55 can schedule this report. It is a snapshot of the stock on hand: the dates are ignored. */
@Component
public class InventoryAgeingRenderer implements ReportRenderer {

    private final InventoryAgeingService service;
    private final ReportExport export;

    public InventoryAgeingRenderer(InventoryAgeingService service, ReportExport export) {
        this.service = service;
        this.export = export;
    }

    @Override
    public String reportId() {
        return "inventory-ageing";
    }

    @Override
    public Rendered render(ReportExport.Format format, LocalDate from, LocalDate to) {
        List<List<String>> rows = new ArrayList<>();
        for (int page = 1; ; page++) {
            InventoryAgeingResponse part = service.report(new PageQuery(page, PageQuery.MAX_SIZE, null, null), null, null, null, null);
            part.items().forEach(item -> rows.add(row(item)));
            if (part.items().isEmpty() || rows.size() >= part.totalItems()) {
                break;
            }
        }
        ReportTable table = new ReportTable("Stock on hand, oldest first",
                List.of("Item", "Type", "Species", "Grade", "Size", "Location", "On hand m3", "Age (days)", "Age band"),
                new float[] {18, 8, 12, 6, 16, 16, 9, 8, 7}, rows, "No stock on hand.");
        return ReportRenderer.of(export.file(format, "inventory-ageing", "Inventory and stock ageing", "As of " + CompanyClock.today(),
                List.of(table), Instant.now()), rows.size());
    }

    private static List<String> row(InventoryAgeingRow item) {
        return List.of(item.itemCode(), Objects.toString(item.itemType(), ""), Objects.toString(item.species(), ""), Objects.toString(item.grade(), ""),
                Objects.toString(item.size(), ""), Objects.toString(item.locationName(), ""), item.onHandM3().toPlainString(),
                String.valueOf(item.ageDays()), item.bucket());
    }
}
