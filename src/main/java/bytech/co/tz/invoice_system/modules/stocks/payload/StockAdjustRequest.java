package bytech.co.tz.invoice_system.modules.stocks.payload;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

// Positive change adds stock (goods received), negative removes it
// (damaged, lost, returned to supplier).
public record StockAdjustRequest(
        @NotNull(message = "change is required")
        @Digits(integer = 13, fraction = 2)
        BigDecimal change

)
{}
