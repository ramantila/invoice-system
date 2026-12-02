package bytech.co.tz.invoice_system.modules.stocks.payload;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record StockRequest(
        @NotNull(message = "store_id is required")
        UUID storeId,

        @NotNull(message = "product_id is required")
        UUID productId,

        @NotNull(message = "quantity is required")
        @DecimalMin(value = "0.00", message = "quantity cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal quantity,

        @DecimalMin(value = "0.00", message = "reorder_level cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal reorderLevel

)
{}
