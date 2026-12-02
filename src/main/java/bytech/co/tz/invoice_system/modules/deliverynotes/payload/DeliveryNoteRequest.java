package bytech.co.tz.invoice_system.modules.deliverynotes.payload;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DeliveryNoteRequest(
        // The tax invoice number, e.g. AVL-TI-0001-26 (any letter case); the note is filled in from that invoice.
        @Size(max = 30)
        String invoiceNumber,

        // Or the invoice's id. Send exactly one of invoiceNumber / invoiceId.
        UUID invoiceId,

        // Warranty period: 12, 24 or 36 months from the day the note is generated.
        @NotNull(message = "warranty_months is required (12, 24 or 36)")
        Integer warrantyMonths,

        // Omitted or empty → everything on the invoice not yet on a delivery note.
        List<@Valid DeliveryNoteItemRequest> items,

        // Omitted → the customer's address from the invoice.
        String deliveryAddress,

        String notes,

        // The customer's purchase order number.
        @Size(max = 100)
        String customerOrderNumber,

        // Omitted → today.
        LocalDate deliveryDate,

        // Person receiving the goods at the customer.
        @Size(max = 255)
        String attention,

        // Omitted → the customer's phone from the invoice.
        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "attention phone number is invalid")
        String attentionPhone,

        // Our person handling the delivery.
        @Size(max = 255)
        String contactPerson,

        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "contact phone number is invalid")
        String contactPhone,

        // Omitted → the logged-in user's name.
        @Size(max = 255)
        String preparedBy,

        @Size(max = 255)
        String authorisedBy

)
{}
