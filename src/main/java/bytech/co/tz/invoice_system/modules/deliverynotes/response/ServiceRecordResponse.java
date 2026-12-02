package bytech.co.tz.invoice_system.modules.deliverynotes.response;

import java.time.LocalDate;
import java.util.UUID;

public record ServiceRecordResponse(
        UUID id,
        // The day the service was done.
        LocalDate serviceDate,
        // When it was due.
        LocalDate dueDate,
        LocalDate nextServiceDate,
        String servicedBy,
        String notes
) {}
