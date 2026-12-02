package bytech.co.tz.invoice_system.modules.deliverynotes.payload;

import jakarta.validation.constraints.Size;

public record DeliverRequest(
        // Name of the person who signed for the goods.
        @Size(max = 255)
        String receivedBy

)
{}
