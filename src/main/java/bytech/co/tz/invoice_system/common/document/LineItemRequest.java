package bytech.co.tz.invoice_system.common.document;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record LineItemRequest(
        @NotNull(message = "product_id is required")
        UUID productId,

        @NotNull(message = "quantity is required")
        @DecimalMin(value = "0.01", message = "quantity must be greater than zero")
        @Digits(integer = 13, fraction = 2)
        BigDecimal quantity,

        // Omitted → the product's current selling price.
        @DecimalMin(value = "0.00", message = "unit_price cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal unitPrice,

        // Omitted → the product's name.
        @Size(max = 255)
        String description,

        // Serial number(s) of the goods on this line.
        @Size(max = 2000)
        String serialNumbers

)
{}
