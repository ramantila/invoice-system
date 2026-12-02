package bytech.co.tz.invoice_system.modules.proformas.payload;

import jakarta.validation.constraints.Size;

public record ProformaConvertRequest(
        // The customer's LPO number, saved on the invoice.
        @Size(max = 100, message = "lpo_number must be at most 100 characters")
        String lpoNumber

)
{}
