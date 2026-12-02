package bytech.co.tz.invoice_system.modules.stocks.response;

import java.math.BigDecimal;
import java.util.UUID;

public record StockResponse(
        UUID id,
        UUID storeId,
        String storeName,
        UUID productId,
        String productName,
        String productCode,
        String unit,
        BigDecimal quantity,
        BigDecimal reorderLevel,
        // True when reorderLevel is set and quantity is at or below it.
        boolean lowStock
) {}
