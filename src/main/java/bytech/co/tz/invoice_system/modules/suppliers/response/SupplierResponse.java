package bytech.co.tz.invoice_system.modules.suppliers.response;

import java.util.UUID;

public record SupplierResponse(
        UUID id,
        String name,
        String code,
        String contactPerson,
        String phone,
        String email,
        String address,
        String tin,
        boolean active
) {}
