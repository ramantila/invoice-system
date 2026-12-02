package bytech.co.tz.invoice_system.modules.lpos.payload;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierDetailsRequest(
        @NotBlank(message = "supplier name is required")
        @Size(max = 255)
        String name,

        String address,

        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "supplier phone number is invalid")
        String phone,

        @Email(message = "supplier email is invalid")
        @Size(max = 255)
        String email

)
{}
