package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;

/**
 * The approval workflow shared by equipment usage and labour records (BR-09: never deleted):
 * <pre>
 *   DRAFT -> SUBMITTED -> APPROVED (locked)
 *   SUBMITTED -> DRAFT          returned for correction, with a note
 *   DRAFT | SUBMITTED -> VOID   with a reason
 * </pre>
 * BR-07: the person who entered a record, or last changed its details, never approves or returns it.
 */
final class RecordWorkflow {

    static final String DRAFT = "DRAFT";
    static final String SUBMITTED = "SUBMITTED";
    static final String APPROVED = "APPROVED";
    static final String VOID = "VOID";

    /** Statuses whose details can still be changed, and that can be voided. */
    static final Set<String> OPEN = Set.of(DRAFT, SUBMITTED);

    private RecordWorkflow() {
    }

    /** 409 INVALID_STATUS once a record is approved or void. */
    static void requireOpen(String status, String what) {
        if (!OPEN.contains(status)) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "This " + what + " is " + status.toLowerCase()
                    + " and can no longer be changed");
        }
    }

    /** BR-07 for approve and return: not the person who entered the record, nor who last changed it. */
    static void requireChecker(Long recordedBy, Long editedBy) {
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(recordedBy, me);
        if (editedBy != null && !Objects.equals(editedBy, recordedBy)) {
            MakerCheckerRule.check(editedBy, me);
        }
    }

    /** A shift's start and end on its work date, and the hours between them. */
    record Shift(java.time.Instant startedAt, java.time.Instant endedAt, BigDecimal hours) {
    }

    /**
     * Works out the shift from the start and end time when both are given. One without the other is a 400. With
     * neither, the shift times stay as they are (null for a record that never had them).
     */
    static Shift shift(LocalDate date, LocalTime start, LocalTime end, String field) {
        if (start == null && end == null) {
            return null;
        }
        if (start == null || end == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Give both the start and the end time",
                    Map.of("field", start == null ? "startTime" : "endTime"));
        }
        return new Shift(FieldRecordLookups.at(date, start), FieldRecordLookups.at(date, end),
                FieldRecordLookups.hoursBetween(start, end, field));
    }

    /** 400 when neither the hours nor a start and end time were given. */
    static void requireHours(BigDecimal hours) {
        if (hours == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Give the hours, or the start and end time",
                    Map.of("field", "hours"));
        }
    }
}
