package bytech.co.tz.invoice_system.modules.users.response;

import bytech.co.tz.invoice_system.modules.users.entity.UserStatus;

import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        UUID storeId,
        String storeName,
        String firstName,
        String middleName,
        String lastName,
        String phone,
        Set<UUID> roleIds,
        Set<String> roleNames,
        String username,
        UserStatus status
) {}
