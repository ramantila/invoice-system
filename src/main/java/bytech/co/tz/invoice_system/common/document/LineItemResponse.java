package bytech.co.tz.invoice_system.common.document;

import java.math.BigDecimal;
import java.util.UUID;

public record LineItemResponse(
        UUID id,
        int lineNumber,
        UUID productId,
        String productCode,
        String description,
        String unit,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        String serialNumbers
) {}
