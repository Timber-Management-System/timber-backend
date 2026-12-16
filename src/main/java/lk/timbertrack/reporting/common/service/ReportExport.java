package lk.timbertrack.reporting.common.service;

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
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.time.CompanyClock;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/**
 * The format=json|csv|pdf switch shared by the reports (FR-50 to FR-55). CSV is UTF-8 with a BOM so Excel reads
 * Sinhala and Tamil names, with formula cells escaped (SEC-16). PDF is A4 landscape with the company name and the time
 * it was generated (Asia/Colombo).
 */
@Component
public class ReportExport {

    public enum Format { JSON, CSV, PDF }

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(CompanyClock.ZONE);
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");
    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final SettingsService settings;

    public ReportExport(SettingsService settings) {
        this.settings = settings;
    }

    /** The format query parameter: json (default), csv or pdf. Anything else is 400 VALIDATION_FAILED. */
    public static Format format(Map<String, String> params) {
        String value = params.get("format");
        if (value == null || value.isBlank()) {
            return Format.JSON;
        }
        try {
            return Format.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "format is json, csv or pdf");
        }
    }

    /** name is the file name without the extension, for example "permit-utilisation". The date is added. */
    public ResponseEntity<byte[]> file(Format format, String name, String title, String subtitle, List<ReportTable> tables, Instant generatedAt) {
        String fileName = name + "-" + CompanyClock.today() + (format == Format.PDF ? ".pdf" : ".csv");
        byte[] body = format == Format.PDF ? pdf(title, subtitle, tables, generatedAt) : csv(tables);
        return ResponseEntity.ok()
                .contentType(format == Format.PDF ? MediaType.APPLICATION_PDF : CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
    }

    /** One CSV; with more than one table each starts with its heading and a blank line separates them. */
    public static byte[] csv(List<ReportTable> tables) {
        StringBuilder out = new StringBuilder("﻿");
        for (int t = 0; t < tables.size(); t++) {
            ReportTable table = tables.get(t);
            if (tables.size() > 1) {
                if (t > 0) {
                    out.append("\r\n");
                }
                out.append(cell(table.heading())).append("\r\n");
            }
            out.append(line(table.columns()));
            table.rows().forEach(row -> out.append(line(row)));
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] pdf(String title, String subtitle, List<ReportTable> tables, Instant generatedAt) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        try {
            PdfWriter.getInstance(pdf, out);
            pdf.addTitle(title);
            pdf.addCreator("TimberTrack");
            pdf.open();
            Font heading = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15);
            Font sub = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 9);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
            Font text = FontFactory.getFont(FontFactory.HELVETICA, 8);
            pdf.add(new Paragraph(settings.companyName(), small));
            pdf.add(new Paragraph(title, heading));
            pdf.add(new Paragraph(subtitle + "  ·  Generated " + STAMP.format(generatedAt) + " (Asia/Colombo)", small));
            for (ReportTable table : tables) {
                pdf.add(new Paragraph(" "));
                if (tables.size() > 1) {
                    pdf.add(new Paragraph(table.heading(), sub));
                    pdf.add(new Paragraph(" ", small));
                }
                PdfPTable grid = new PdfPTable(table.widths());
                grid.setWidthPercentage(100);
                grid.setHeaderRows(1);
                for (String column : table.columns()) {
                    PdfPCell head = new PdfPCell(new Phrase(column, bold));
                    head.setBackgroundColor(new Color(230, 236, 230));
                    grid.addCell(head);
                }
                for (List<String> row : table.rows()) {
                    for (String value : row) {
                        PdfPCell c = new PdfPCell(new Phrase(value == null ? "" : value, text));
                        if (value != null && NUMBER.matcher(value).matches()) {
                            c.setHorizontalAlignment(Element.ALIGN_RIGHT);
                        }
                        grid.addCell(c);
                    }
                }
                if (table.rows().isEmpty()) {
                    PdfPCell none = new PdfPCell(new Phrase(table.empty(), text));
                    none.setColspan(table.columns().size());
                    none.setHorizontalAlignment(Element.ALIGN_CENTER);
                    grid.addCell(none);
                }
                pdf.add(grid);
            }
        } catch (DocumentException ex) {
            throw new IllegalStateException("Could not build the report PDF", ex);
        } finally {
            pdf.close();
        }
        return out.toByteArray();
    }

    /** A number as plain text (no exponent, no trailing zeros); empty for null. */
    public static String num(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    public static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String line(List<String> cells) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(cell(cells.get(i)));
        }
        return line.append("\r\n").toString();
    }

    /** SEC-16: text starting with = + - @ gets a leading quote so spreadsheets do not run it. Numbers are left alone. */
    static String cell(String value) {
        String text = value == null ? "" : value;
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0 && !NUMBER.matcher(text).matches()) {
            text = "'" + text;
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
