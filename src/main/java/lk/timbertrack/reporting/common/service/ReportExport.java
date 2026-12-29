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
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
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
 * The format=json|csv|pdf|xlsx switch shared by the reports (FR-50 to FR-55). CSV is UTF-8 with a BOM so Excel reads
 * Sinhala and Tamil names, with formula cells escaped (SEC-16). PDF is A4 landscape with the company name and the time
 * it was generated (Asia/Colombo). XLSX has one sheet per table, numbers as numbers.
 */
@Component
public class ReportExport {

    public enum Format { JSON, CSV, PDF, XLSX }

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(CompanyClock.ZONE);
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");
    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);
    public static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final SettingsService settings;

    public ReportExport(SettingsService settings) {
        this.settings = settings;
    }

    /** The format query parameter: json (default), csv, pdf or xlsx. Anything else is 400 VALIDATION_FAILED. */
    public static Format format(Map<String, String> params) {
        String value = params.get("format");
        if (value == null || value.isBlank()) {
            return Format.JSON;
        }
        try {
            return Format.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "format is json, csv, pdf or xlsx");
        }
    }

    /** name is the file name without the extension, for example "permit-utilisation". The date is added. */
    public ResponseEntity<byte[]> file(Format format, String name, String title, String subtitle, List<ReportTable> tables, Instant generatedAt) {
        String fileName = name + "-" + CompanyClock.today() + "." + format.name().toLowerCase(Locale.ROOT);
        return ResponseEntity.ok()
                .contentType(mediaType(format))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(bytes(format, title, subtitle, tables, generatedAt));
    }

    /** The file's bytes in a format other than JSON. */
    public byte[] bytes(Format format, String title, String subtitle, List<ReportTable> tables, Instant generatedAt) {
        return switch (format) {
            case PDF -> pdf(title, subtitle, tables, generatedAt);
            case XLSX -> xlsx(tables);
            default -> csv(tables);
        };
    }

    public static MediaType mediaType(Format format) {
        return switch (format) {
            case PDF -> MediaType.APPLICATION_PDF;
            case XLSX -> XLSX;
            case CSV -> CSV;
            default -> MediaType.APPLICATION_JSON;
        };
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

    /** A minimal Office Open XML workbook: one sheet per table, a header row, text as inline strings. */
    public static byte[] xlsx(List<ReportTable> tables) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            StringBuilder types = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>");
            StringBuilder sheets = new StringBuilder();
            StringBuilder rels = new StringBuilder();
            List<String> names = new java.util.ArrayList<>();
            for (int i = 1; i <= tables.size(); i++) {
                types.append("<Override PartName=\"/xl/worksheets/sheet").append(i)
                        .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
                String name = sheetName(tables.get(i - 1).heading(), i, names);
                sheets.append("<sheet name=\"").append(xml(name)).append("\" sheetId=\"").append(i).append("\" r:id=\"rId").append(i).append("\"/>");
                rels.append("<Relationship Id=\"rId").append(i)
                        .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                        .append(i).append(".xml\"/>");
            }
            entry(zip, "[Content_Types].xml", types.append("</Types>").toString());
            entry(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\""
                    + " Target=\"xl/workbook.xml\"/></Relationships>");
            entry(zip, "xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\""
                    + " xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>" + sheets + "</sheets></workbook>");
            entry(zip, "xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" + rels + "</Relationships>");
            for (int i = 1; i <= tables.size(); i++) {
                ReportTable table = tables.get(i - 1);
                StringBuilder sheet = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
                row(sheet, 1, table.columns());
                for (int r = 0; r < table.rows().size(); r++) {
                    row(sheet, r + 2, table.rows().get(r));
                }
                entry(zip, "xl/worksheets/sheet" + i + ".xml", sheet.append("</sheetData></worksheet>").toString());
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not build the report workbook", ex);
        }
        return out.toByteArray();
    }

    private static void row(StringBuilder sheet, int r, List<String> cells) {
        sheet.append("<row r=\"").append(r).append("\">");
        for (int c = 0; c < cells.size(); c++) {
            String value = cells.get(c) == null ? "" : cells.get(c);
            String ref = column(c) + r;
            if (r > 1 && NUMBER.matcher(value).matches()) {
                sheet.append("<c r=\"").append(ref).append("\"><v>").append(value).append("</v></c>");
            } else {
                sheet.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(xml(value))
                        .append("</t></is></c>");
            }
        }
        sheet.append("</row>");
    }

    private static String column(int index) {
        StringBuilder name = new StringBuilder();
        for (int n = index + 1; n > 0; n = (n - 1) / 26) {
            name.insert(0, (char) ('A' + (n - 1) % 26));
        }
        return name.toString();
    }

    /** Excel sheet names: at most 31 characters, none of []:*?/\, and unique. */
    private static String sheetName(String heading, int index, List<String> used) {
        String name = (heading == null || heading.isBlank() ? "Sheet " + index : heading).replaceAll("[\\[\\]:*?/\\\\]", " ").trim();
        if (name.length() > 31) {
            name = name.substring(0, 31).trim();
        }
        String unique = name;
        for (int n = 2; used.contains(unique.toLowerCase(Locale.ROOT)); n++) {
            String suffix = " " + n;
            unique = name.substring(0, Math.min(name.length(), 31 - suffix.length())) + suffix;
        }
        used.add(unique.toLowerCase(Locale.ROOT));
        return unique;
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /** XML text: the five entities escaped and control characters XML does not allow removed. */
    private static String xml(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (char ch : value.toCharArray()) {
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> {
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {
                        out.append(ch);
                    }
                }
            }
        }
        return out.toString();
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
