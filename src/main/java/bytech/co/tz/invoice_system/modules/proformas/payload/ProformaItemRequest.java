package bytech.co.tz.invoice_system.modules.proformas.payload;

import bytech.co.tz.invoice_system.common.document.LineItemRequest;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

// A proforma line: the usual line fields plus an optional discount on this line.
public record ProformaItemRequest(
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
        String serialNumbers,

        // Line discount as a percentage of quantity × unit price, e.g. 10 for 10%.
        @DecimalMin(value = "0.00", message = "item discount_percent cannot be negative")
        @DecimalMax(value = "100.00", message = "item discount_percent cannot exceed 100")
        @Digits(integer = 3, fraction = 2)
        BigDecimal discountPercent,

        // Or a fixed amount off the whole line. Send at most one of discountPercent / discountAmount.
        @DecimalMin(value = "0.00", message = "item discount_amount cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal discountAmount

)
{
    public LineItemRequest toLineItemRequest() {
        return new LineItemRequest(productId, quantity, unitPrice, description, serialNumbers);
    }
}
