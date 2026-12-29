package lk.timbertrack.transport.fr21_delivery_notes.service;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-21 printable delivery note. */
@Service
public class DeliveryNotesExtrasService {

    private final DeliveryNotePageService notes;
    private final SettingsService settings;

    public DeliveryNotesExtrasService(DeliveryNotePageService notes, SettingsService settings) {
        this.notes = notes;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public byte[] pdf(String noteNoOrId) {
        DeliveryNoteView note = notes.get(noteNoOrId);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(pdf, out);
        pdf.open();
        pdf.add(text(settings.companyName(), 10));
        pdf.add(new Paragraph("Delivery note " + note.noteNo(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16)));
        for (String line : new String[] {
                "Date: " + value(note.issuedDate()), "Trip: " + value(note.tripCode()),
                "Transport permit: " + value(note.permitRef()),
                "Felling permits: " + value(String.join(", ", note.fellingPermits())),
                "From: " + value(note.originSite()), "To: " + value(note.destinationMill()),
                "Vehicle: " + value(note.vehicleNo()), "Driver: " + value(note.driverName())}) {
            pdf.add(text(line, 10));
        }
        pdf.add(new Paragraph(" "));
        PdfPTable table = new PdfPTable(new float[] {8, 24, 24, 22, 11, 11});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        for (String head : new String[] {"No.", "Log", "Tree", "Species", "Length (m)", "Volume (m3)"}) {
            table.addCell(new Phrase(head, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9)));
        }
        for (DeliveryNoteView.Line line : note.lines()) {
            for (Object cell : new Object[] {line.position(), line.logId(), line.treeId(), line.species(), line.lengthM(),
                    line.volumeM3()}) {
                table.addCell(new Phrase(value(cell), FontFactory.getFont(FontFactory.HELVETICA, 9)));
            }
        }
        pdf.add(table);
        pdf.add(text("Total: " + note.totalLogs() + " logs, " + value(note.totalVolumeM3()) + " m3", 10));
        pdf.add(new Paragraph(" "));
        for (String who : new String[] {"Dispatched by", "Driver", "Received by"}) {
            pdf.add(new Paragraph(30, who + ": ______________________        Date: ____________",
                    FontFactory.getFont(FontFactory.HELVETICA, 10)));
        }
        pdf.close();
        return out.toByteArray();
    }

    private static Paragraph text(String value, int size) {
        return new Paragraph(value, FontFactory.getFont(FontFactory.HELVETICA, size));
    }

    private static String value(Object value) {
        return value == null || value.toString().isBlank() ? "-" : value.toString();
    }
}
