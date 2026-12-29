package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import jakarta.validation.constraints.Size;

/** A log scanned in (received = true) or marked missing (false). Without received the mark is flipped. */
public record LogScanRequest(Boolean received, @Size(max = 120) String scannedBy) {
}
