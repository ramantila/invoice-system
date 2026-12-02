package bytech.co.tz.invoice_system.modules.deliverynotes.payload;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ServiceDoneRequest(
        // The day the service was done. Omitted → today.
        @PastOrPresent(message = "service_date cannot be in the future")
        LocalDate serviceDate,

        // Technician who did it. Omitted → the logged-in user's name.
        @Size(max = 255)
        String servicedBy,

        String notes

)
{}
