package bytech.co.tz.invoice_system.modules.lpos.response;

import java.math.BigDecimal;
import java.util.UUID;

public record LpoItemResponse(
        UUID id,
        int lineNumber,
        UUID productId,
        String productCode,
        String description,
        String unit,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        BigDecimal receivedQuantity,
        BigDecimal remainingQuantity
) {}
