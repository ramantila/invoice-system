package bytech.co.tz.invoice_system.modules.proformas.payload;

import bytech.co.tz.invoice_system.modules.proformas.entity.ProformaStatus;
import jakarta.validation.constraints.NotNull;

// SENT, ACCEPTED, REJECTED or CANCELLED. CONVERTED is set by /convert.
public record ProformaStatusRequest(
        @NotNull(message = "status is required")
        ProformaStatus status

)
{}
