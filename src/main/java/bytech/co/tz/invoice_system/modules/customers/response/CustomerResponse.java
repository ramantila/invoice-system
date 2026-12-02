package bytech.co.tz.invoice_system.modules.customers.response;

import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String name,
        String code,
        String phone,
        String email,
        String poBox,
        String address,
        String city,
        String tin,
        String vrn,
        boolean active
) {}
