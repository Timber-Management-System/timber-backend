package lk.timbertrack.sales.fr43_export_sales.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Request bodies of the FR-43 page actions. */
public final class ExportPageRequests {

    private ExportPageRequests() {
    }

    /** Move between DRAFT and PENDING_DOCS. */
    public record Stage(@NotNull @Pattern(regexp = "DRAFT|PENDING_DOCS") String orderStatus) {
    }

    /** An uploaded document: its number and file. fileUrl is kept only when it is a lasting http(s) link. */
    public record Upload(@NotBlank @Size(max = 64) String number, @NotBlank @Size(max = 255) String fileName, @Size(max = 120) String mimeType,
            @Size(max = 2000) String fileUrl) {
    }

    /** The approver's check of one document. DEFECTIVE needs a defectNote. */
    public record Verify(@NotNull @Pattern(regexp = "UNVERIFIED|VERIFIED|DEFECTIVE") String status, @Size(max = 500) String defectNote) {
    }

    /** Send the order back with a checklist of the documents to replace and the fields Sales may change. */
    public record Revision(@NotBlank @Size(max = 500) String note, List<String> allowedDocTypes, List<String> allowedFields,
            Map<String, String> docDefectNotes) {
    }

    /** Release for dispatch (optional reason) or reject (reason required). */
    public record Decision(@Size(max = 500) String reason) {
    }

    public record Dispatch(@NotNull LocalDate dispatchDate, @Size(max = 500) String note) {
    }
}
