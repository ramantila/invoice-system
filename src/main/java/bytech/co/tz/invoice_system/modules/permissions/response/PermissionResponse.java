package bytech.co.tz.invoice_system.modules.permissions.response;

import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String name
) {}
