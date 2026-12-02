package bytech.co.tz.invoice_system.modules.permissions.payload;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PermissionRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100)
        String name

)
{}
