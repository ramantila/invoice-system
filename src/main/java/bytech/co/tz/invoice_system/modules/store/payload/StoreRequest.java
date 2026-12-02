package bytech.co.tz.invoice_system.modules.store.payload;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StoreRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        // Printed in delivery note numbers; stored in upper case.
        @NotBlank(message = "code is required")
        @Pattern(regexp = "^[A-Za-z0-9]{1,10}$", message = "code must be 1-10 letters or digits")
        String code

)
{}
