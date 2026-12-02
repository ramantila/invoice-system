package bytech.co.tz.invoice_system.modules.lpos.payload;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record LpoRequest(
        // The store the goods will be received into.
        @NotNull(message = "store_id is required")
        UUID storeId,

        // A saved supplier; their details are copied onto the LPO.
        UUID supplierId,

        // Or supplier details typed in on the LPO. Send exactly one of supplierId / supplier.
        @Valid
        SupplierDetailsRequest supplier,

        // Omitted → today.
        LocalDate issueDate,

        // Omitted → TZS.
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "currency must be a 3-letter code, e.g. TZS")
        String currency,

        @Size(max = 100)
        String quotationReference,

        // Buyer block; each omitted field → our company details from app.lpo.buyer.*.
        @Size(max = 255)
        String buyerName,

        String buyerAddress,

        @Size(max = 255)
        String buyerContact,

        // "Terms / Remarks".
        String terms,

        // Omitted → the logged-in user's name.
        @Size(max = 255)
        String preparedBy,

        @NotEmpty(message = "items must contain at least one line")
        List<@Valid LpoItemRequest> items

)
{}
