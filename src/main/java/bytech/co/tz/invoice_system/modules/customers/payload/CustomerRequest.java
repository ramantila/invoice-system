package bytech.co.tz.invoice_system.modules.customers.payload;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        // Customer ID; stored in upper case.
        @NotBlank(message = "code is required")
        @Pattern(regexp = "^[A-Za-z0-9]{1,10}$", message = "code must be 1-10 letters or digits")
        String code,

        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "phone number is invalid")
        String phone,

        @Email(message = "email is invalid")
        @Size(max = 255)
        String email,

        @Size(max = 50)
        String poBox,

        // Plot no. / street.
        String address,

        // City, country.
        @Size(max = 100)
        String city,

        @Size(max = 30)
        String tin,

        // VAT Registration Number.
        @Size(max = 30)
        String vrn,

        // Omitted → true on create, unchanged on update.
        Boolean active

)
{}
