package lk.timbertrack.felling.fr16_felled_trees.api.dto;

import jakarta.validation.constraints.Size;

/** Body of POST /felling/felled-trees/{id}/void: why the record was a mistake (10 characters or more). */
public record ReasonRequest(@Size(max = 1000) String reason) {
}
