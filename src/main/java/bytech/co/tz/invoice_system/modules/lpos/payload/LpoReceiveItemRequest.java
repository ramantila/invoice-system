package bytech.co.tz.invoice_system.modules.lpos.payload;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record LpoReceiveItemRequest(
        @NotNull(message = "lpo_item_id is required")
        UUID lpoItemId,

        @NotNull(message = "quantity is required")
        @DecimalMin(value = "0.01", message = "quantity must be greater than zero")
        @Digits(integer = 13, fraction = 2)
        BigDecimal quantity

)
{}
