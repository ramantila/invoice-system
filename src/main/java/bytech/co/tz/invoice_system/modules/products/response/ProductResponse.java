package bytech.co.tz.invoice_system.modules.products.response;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String name,
        String code,
        String description,
        String unit,
        BigDecimal costPrice,
        BigDecimal sellingPrice,
        boolean active
) {}
