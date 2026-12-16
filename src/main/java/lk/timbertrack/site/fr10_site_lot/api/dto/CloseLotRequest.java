package lk.timbertrack.site.fr10_site_lot.api.dto;

import jakarta.validation.constraints.Size;

/** Close a lot when work on it is finished. The reason is kept on the lot and in the audit log (at least 10 characters). */
public record CloseLotRequest(@Size(max = 1000) String reason, Long version) {
}
