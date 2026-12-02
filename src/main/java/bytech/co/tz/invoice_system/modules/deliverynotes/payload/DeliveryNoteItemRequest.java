package bytech.co.tz.invoice_system.modules.deliverynotes.payload;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryNoteItemRequest(
        @NotNull(message = "invoice_item_id is required")
        UUID invoiceItemId,

        @NotNull(message = "quantity is required")
        @DecimalMin(value = "0.01", message = "quantity must be greater than zero")
        @Digits(integer = 13, fraction = 2)
        BigDecimal quantity,

        // Serial numbers / remarks for this line.
        @Size(max = 1000)
        String remarks

)
{}
