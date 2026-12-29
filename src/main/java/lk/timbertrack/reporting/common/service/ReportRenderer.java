package lk.timbertrack.reporting.common.service;

import java.time.LocalDate;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

/**
 * A report that FR-55 can produce on a schedule or on "Run now". Each report FR registers one as a Spring bean;
 * reportId is the id in the frontend's report catalog (utils/catalog.ts), for example "permit-utilization".
 */
public interface ReportRenderer {

    String reportId();

    /** The report as a file for from..to (inclusive). A snapshot report passes the run date for both. */
    Rendered render(ReportExport.Format format, LocalDate from, LocalDate to);

    /** The file, its name and type, and how many data rows it holds. */
    record Rendered(byte[] content, String fileName, String contentType, int rows) {
    }

    /** Wraps what a report's file endpoint returns. */
    static Rendered of(ResponseEntity<byte[]> file, int rows) {
        String disposition = file.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
        String name = disposition == null ? "report" : ContentDisposition.parse(disposition).getFilename();
        String type = file.getHeaders().getContentType() == null ? "application/octet-stream" : file.getHeaders().getContentType().toString();
        return new Rendered(file.getBody(), name, type, rows);
    }
}
