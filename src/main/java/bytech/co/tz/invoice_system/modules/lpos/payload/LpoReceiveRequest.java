package bytech.co.tz.invoice_system.modules.lpos.payload;

import jakarta.validation.Valid;

import java.util.List;

public record LpoReceiveRequest(
        // Omitted or empty → everything still outstanding.
        List<@Valid LpoReceiveItemRequest> items

)
{}
