package bytech.co.tz.invoice_system.modules.proformas.response;

import java.math.BigDecimal;
import java.util.UUID;

public record ProformaItemResponse(
        UUID id,
        int lineNumber,
        UUID productId,
        String productCode,
        String description,
        String unit,
        BigDecimal quantity,
        BigDecimal unitPrice,
        // quantity × unit price, before the line discount.
        BigDecimal grossAmount,
        // Null when a fixed line discount amount was given.
        BigDecimal discountPercent,
        BigDecimal discountAmount,
        // Gross amount less the line discount.
        BigDecimal lineTotal,
        String serialNumbers
) {}
