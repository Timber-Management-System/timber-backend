package lk.timbertrack.felling.fr15_work_orders.api.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * Add or change a work order (S-04.1). {@code teamId} is the team code or id, {@code coordinator} the name of a user who
 * may coordinate felling (GET /felling/coordinators), {@code equipment} items from the form options. The lot's permit
 * and location are copied by the server. Send {@code version} on update.
 */
public record WorkOrderInput(
        @NotNull @JsonFormat(pattern = "yyyy-MM-dd") LocalDate scheduledDate,
        @NotNull Long siteLotId,
        @NotBlank @Size(max = 60) String teamId,
        @NotBlank @Size(max = 200) String coordinator,
        @NotNull @Size(min = 1, max = 10) List<@NotBlank @Size(max = 60) String> equipment,
        @NotNull @Min(1) @Max(500) Integer targetTrees,
        @Size(max = 1000) String notes,
        Long version) {
}
