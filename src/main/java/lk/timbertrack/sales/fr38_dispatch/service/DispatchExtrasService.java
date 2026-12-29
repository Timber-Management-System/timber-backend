package lk.timbertrack.sales.fr38_dispatch.service;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.error.NotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-38: the printable dispatch note. */
@Service
public class DispatchExtrasService {

    private final JdbcTemplate jdbc;
    private final SettingsService settings;

    public DispatchExtrasService(JdbcTemplate jdbc, SettingsService settings) {
        this.jdbc = jdbc;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public byte[] note(Long id) {
        List<Map<String, Object>> found = jdbc.queryForList("""
                SELECT d.dispatch_no, d.dispatch_date, d.driver_name, d.status, d.received_by, o.order_no, c.name AS customer,
                       c.address, v.reg_no
                  FROM sales.dispatches d
                  JOIN sales.sales_orders o ON o.id = d.order_id
                  JOIN sales.customers c ON c.id = o.customer_id
                  LEFT JOIN transport.vehicles v ON v.id = d.vehicle_id
                 WHERE d.id = ?
                """, id);
        if (found.isEmpty()) {
            throw new NotFoundException("sales.dispatches", id);
        }
        Map<String, Object> d = found.get(0);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(pdf, out);
        pdf.open();
        pdf.add(new Paragraph(settings.companyName(), FontFactory.getFont(FontFactory.HELVETICA, 10)));
        pdf.add(new Paragraph("Dispatch note " + d.get("dispatch_no"), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16)));
        for (String line : new String[] {"Date: " + text(d.get("dispatch_date")), "Sales order: " + text(d.get("order_no")),
                "Customer: " + text(d.get("customer")), "Address: " + text(d.get("address")),
                "Vehicle: " + text(d.get("reg_no")), "Driver: " + text(d.get("driver_name")), "Status: " + text(d.get("status"))}) {
            pdf.add(new Paragraph(line, FontFactory.getFont(FontFactory.HELVETICA, 10)));
        }
        pdf.add(new Paragraph(" "));
        PdfPTable table = new PdfPTable(new float[] {30, 50, 20});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        for (String head : new String[] {"Item", "Description", "Quantity (m3)"}) {
            table.addCell(new Phrase(head, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9)));
        }
        jdbc.query("""
                SELECT s.item_code, concat_ws(' ', sp.common_name, s.grade, s.size) AS description, l.quantity_m3
                  FROM sales.dispatch_lines l
                  LEFT JOIN inventory.stock_items s ON s.id = l.stock_item_id
                  LEFT JOIN admin.species sp ON sp.id = s.species_id
                 WHERE l.dispatch_id = ? AND l.quantity_m3 > 0 ORDER BY l.id
                """, rs -> {
                    for (String cell : new String[] {text(rs.getString("item_code")), text(rs.getString("description")),
                            text(rs.getBigDecimal("quantity_m3"))}) {
                        table.addCell(new Phrase(cell, FontFactory.getFont(FontFactory.HELVETICA, 9)));
                    }
                }, id);
        pdf.add(table);
        pdf.add(new Paragraph(" "));
        pdf.add(new Paragraph("Received by: " + (d.get("received_by") == null ? "______________________" : d.get("received_by")),
                FontFactory.getFont(FontFactory.HELVETICA, 10)));
        pdf.close();
        return out.toByteArray();
    }

    private static String text(Object value) {
        return value == null ? "-" : value.toString();
    }
}
