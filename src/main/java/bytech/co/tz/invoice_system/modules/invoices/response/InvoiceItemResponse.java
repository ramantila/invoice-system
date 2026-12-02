package bytech.co.tz.invoice_system.modules.invoices.response;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceItemResponse(
        UUID id,
        int lineNumber,
        UUID productId,
        String productCode,
        String description,
        String unit,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        String serialNumbers,
        // On delivered delivery notes.
        BigDecimal deliveredQuantity,
        // Not yet on any pending or delivered delivery note.
        BigDecimal remainingQuantity
) {}
