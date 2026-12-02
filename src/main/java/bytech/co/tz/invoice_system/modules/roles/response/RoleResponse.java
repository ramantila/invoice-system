package bytech.co.tz.invoice_system.modules.roles.response;

import bytech.co.tz.invoice_system.modules.permissions.response.PermissionResponse;

import java.util.List;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        String name,
        String description,
        boolean active,
        List<PermissionResponse> permissions
) {}
