package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

public record SupplierPaymentRequest(
        @NotNull(groups = OnCreate.class) Long supplierId,
        Long poId,
        @NotNull(groups = OnCreate.class) LocalDate paymentDate,
        @NotNull(groups = OnCreate.class)
        @DecimalMin(value = "0.01", groups = OnCreate.class) BigDecimal amountLkr,
        @NotNull(groups = OnCreate.class) String paymentMethod,
        @NotNull(groups = OnCreate.class) String status,
        @Size(max = 150) String transactionReference,
        @Size(max = 4000) String notes,
        @NotNull(groups = OnUpdate.class) Long version) {
}
