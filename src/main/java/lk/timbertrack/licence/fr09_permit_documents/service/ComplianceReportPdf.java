package lk.timbertrack.licence.fr09_permit_documents.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentView;
import org.springframework.stereotype.Component;

/** FR-09 compliance report as an A4 landscape PDF: one row per verified document, each traceable to its licence or permit. */
@Component
public class ComplianceReportPdf {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(CompanyClock.ZONE);
    private static final String[] COLUMNS = {"Document", "Title", "Linked record", "Category", "Revision", "Uploaded", "Verified by", "SHA-256"};

    private final SettingsService settings;

    public ComplianceReportPdf(SettingsService settings) {
        this.settings = settings;
    }

    public byte[] build(String docNo, String title, String scope, LocalDate from, LocalDate to, List<PermitDocumentView> rows, Instant generatedAt) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        try {
            PdfWriter.getInstance(pdf, out);
            pdf.addTitle(title);
            pdf.addCreator("TimberTrack");
            pdf.open();
            Font heading = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 9);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
            Font cell = FontFactory.getFont(FontFactory.HELVETICA, 8);
            pdf.add(new Paragraph(settings.companyName(), small));
            pdf.add(new Paragraph(title, heading));
            pdf.add(new Paragraph(docNo + "  ·  Period " + from + " to " + to + "  ·  Scope " + scope.replace('_', ' ').toLowerCase()
                    + "  ·  Generated " + STAMP.format(generatedAt) + " (Asia/Colombo)", small));
            pdf.add(new Paragraph(rows.size() + " verified documents for "
                    + rows.stream().map(PermitDocumentView::linkedRef).distinct().count() + " licences and permits.", small));
            pdf.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[] {9, 20, 11, 11, 6, 10, 12, 21});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            for (String column : COLUMNS) {
                PdfPCell head = new PdfPCell(new Phrase(column, bold));
                head.setBackgroundColor(new Color(230, 236, 230));
                table.addCell(head);
            }
            for (PermitDocumentView d : rows) {
                table.addCell(new Phrase(d.docId(), cell));
                table.addCell(new Phrase(d.title(), cell));
                table.addCell(new Phrase(d.linkedRef(), cell));
                table.addCell(new Phrase(d.category().replace('_', ' ').toLowerCase(), cell));
                table.addCell(new Phrase("v" + d.version() + ".0", cell));
                table.addCell(new Phrase(STAMP.format(d.uploadedAt()).substring(0, 10), cell));
                table.addCell(new Phrase(verifier(d), cell));
                table.addCell(new Phrase(d.checksumSha256(), FontFactory.getFont(FontFactory.COURIER, 6)));
            }
            if (rows.isEmpty()) {
                PdfPCell none = new PdfPCell(new Phrase("No verified documents in this period.", cell));
                none.setColspan(COLUMNS.length);
                none.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(none);
            }
            pdf.add(table);
            pdf.add(new Paragraph(" "));
            pdf.add(new Paragraph("Records are kept for at least 7 years and are never deleted (BR-09). "
                    + "Each SHA-256 identifies the exact file that was verified.", small));
        } catch (DocumentException ex) {
            throw new IllegalStateException("Could not build the compliance report", ex);
        } finally {
            pdf.close();
        }
        return out.toByteArray();
    }

    private static String verifier(PermitDocumentView d) {
        return d.audit().stream().filter(a -> "VERIFIED".equals(a.action())).map(PermitDocumentView.AuditEntry::by).findFirst().orElse("");
    }
}
