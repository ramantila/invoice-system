package bytech.co.tz.invoice_system.modules.deliverynotes.response;

import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryNoteItemResponse(
        UUID id,
        int lineNumber,
        UUID invoiceItemId,
        UUID productId,
        String productCode,
        String description,
        String unit,
        BigDecimal quantity,
        String remarks
) {}
