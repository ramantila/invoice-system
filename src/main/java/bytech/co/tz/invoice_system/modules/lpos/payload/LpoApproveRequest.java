package bytech.co.tz.invoice_system.modules.lpos.payload;

import jakarta.validation.constraints.Size;

public record LpoApproveRequest(
        // Managing Director / CFO. Omitted → the logged-in user's name.
        @Size(max = 255)
        String approvedBy

)
{}
