package bytech.co.tz.invoice_system.modules.stocks.payload;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

// Sets the quantity directly (e.g. after a stock count). Store and product
// can't be changed; delete the record and create a new one instead.
public record StockUpdateRequest(
        @NotNull(message = "quantity is required")
        @DecimalMin(value = "0.00", message = "quantity cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal quantity,

        @DecimalMin(value = "0.00", message = "reorder_level cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal reorderLevel

)
{}
