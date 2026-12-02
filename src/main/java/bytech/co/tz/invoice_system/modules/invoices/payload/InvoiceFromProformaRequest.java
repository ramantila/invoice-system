package bytech.co.tz.invoice_system.modules.invoices.payload;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InvoiceFromProformaRequest(
        // e.g. AVL-PI-0001-26
        @NotBlank(message = "proforma_number is required")
        String proformaNumber,

        // The customer's LPO number, saved on the invoice.
        @NotBlank(message = "lpo_number is required")
        @Size(max = 100, message = "lpo_number must be at most 100 characters")
        String lpoNumber

)
{}
