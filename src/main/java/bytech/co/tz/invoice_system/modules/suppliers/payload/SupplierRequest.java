package bytech.co.tz.invoice_system.modules.suppliers.payload;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        // Optional; stored in upper case.
        @Pattern(regexp = "^[A-Za-z0-9]{1,10}$", message = "code must be 1-10 letters or digits")
        String code,

        @Size(max = 255)
        String contactPerson,

        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "phone number is invalid")
        String phone,

        @Email(message = "email is invalid")
        @Size(max = 255)
        String email,

        String address,

        @Size(max = 30)
        String tin,

        // Omitted → true on create, unchanged on update.
        Boolean active

)
{}
