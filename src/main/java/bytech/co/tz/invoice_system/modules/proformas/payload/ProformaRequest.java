package bytech.co.tz.invoice_system.modules.proformas.payload;

import bytech.co.tz.invoice_system.common.document.CustomerDetailsRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProformaRequest(
        @NotNull(message = "store_id is required")
        UUID storeId,

        // A saved customer; their details are copied onto the document.
        UUID customerId,

        // Or customer details typed in on the document. Send exactly one of customerId / customer.
        @Valid
        CustomerDetailsRequest customer,

        // Omitted → today.
        LocalDate issueDate,

        // Last day the quoted prices hold.
        LocalDate validUntil,

        @DecimalMin(value = "0.00", message = "discount_amount cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal discountAmount,

        // Or a percentage of the subtotal (after line discounts), e.g. 5 for 5%.
        // Send at most one of discountAmount / discountPercent.
        @DecimalMin(value = "0.00", message = "discount_percent cannot be negative")
        @DecimalMax(value = "100.00", message = "discount_percent cannot exceed 100")
        @Digits(integer = 3, fraction = 2)
        BigDecimal discountPercent,

        // Percentage, e.g. 18 for 18% VAT. Omitted → 0.
        @DecimalMin(value = "0.00", message = "tax_rate cannot be negative")
        @DecimalMax(value = "100.00", message = "tax_rate cannot exceed 100")
        @Digits(integer = 3, fraction = 2)
        BigDecimal taxRate,

        String notes,

        @NotEmpty(message = "items must contain at least one line")
        List<@Valid ProformaItemRequest> items

)
{}
