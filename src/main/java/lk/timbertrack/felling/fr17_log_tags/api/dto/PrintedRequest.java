package lk.timbertrack.felling.fr17_log_tags.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** POST /felling/logs/printed: the logs whose QR tags were just printed. */
public record PrintedRequest(@NotEmpty @Size(max = 500) List<String> ids) {
}
