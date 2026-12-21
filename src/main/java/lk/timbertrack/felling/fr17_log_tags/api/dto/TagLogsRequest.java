package lk.timbertrack.felling.fr17_log_tags.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** POST /felling/felled-trees/{id}/logs: the logs the stem was cut into, in order (1 to 30), and remarks for all of them. */
public record TagLogsRequest(@NotEmpty @Size(max = 30) List<@Valid LogPieceInput> pieces, @Size(max = 2000) String remarks) {
}
