package bytech.co.tz.invoice_system.modules.store.response;

import java.util.UUID;

public record StoreResponse(
        UUID id,
        String name,
        String code
) {}
