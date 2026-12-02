package bytech.co.tz.invoice_system.modules.products.payload;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @NotBlank(message = "code is required")
        @Size(max = 50)
        String code,

        String description,

        @NotBlank(message = "unit is required")
        @Size(max = 30)
        String unit,

        @DecimalMin(value = "0.00", message = "cost_price cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal costPrice,

        @NotNull(message = "selling_price is required")
        @DecimalMin(value = "0.00", message = "selling_price cannot be negative")
        @Digits(integer = 13, fraction = 2)
        BigDecimal sellingPrice,

        // Omitted on create → defaults to true (active). Omitted on update
        // → leaves the existing value untouched.
        Boolean active

)
{}
