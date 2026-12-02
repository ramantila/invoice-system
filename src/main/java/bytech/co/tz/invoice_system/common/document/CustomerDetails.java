package bytech.co.tz.invoice_system.common.document;

import bytech.co.tz.invoice_system.modules.customers.entity.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Customer details printed on a proforma or invoice, kept on the document
// itself so later edits elsewhere never change an issued document.
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDetails {
    @Column(name = "customer_name", nullable = false)
    private String name;

    @Column(name = "customer_phone", length = 20)
    private String phone;

    @Column(name = "customer_email")
    private String email;

    @Column(name = "customer_po_box", length = 50)
    private String poBox;

    // Plot no. / street.
    @Column(name = "customer_address", columnDefinition = "TEXT")
    private String address;

    // City, country.
    @Column(name = "customer_city", length = 100)
    private String city;

    // Taxpayer Identification Number.
    @Column(name = "customer_tin", length = 30)
    private String tin;

    // VAT Registration Number.
    @Column(name = "customer_vrn", length = 30)
    private String vrn;

    // Short code printed in delivery note numbers, e.g. TANESCO.
    @Column(name = "customer_code", length = 10)
    private String code;

    public static CustomerDetails from(CustomerDetailsRequest request) {
        return new CustomerDetails(
                request.name().trim(),
                trimToNull(request.phone()),
                trimToNull(request.email()),
                trimToNull(request.poBox()),
                trimToNull(request.address()),
                trimToNull(request.city()),
                trimToNull(request.tin()),
                trimToNull(request.vrn()),
                request.code() == null || request.code().isBlank()
                        ? null
                        : request.code().trim().toUpperCase(Locale.ROOT)
        );
    }

    public static CustomerDetails from(Customer customer) {
        return new CustomerDetails(
                customer.getName(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getPoBox(),
                customer.getAddress(),
                customer.getCity(),
                customer.getTin(),
                customer.getVrn(),
                customer.getCode()
        );
    }

    public CustomerDetails copy() {
        return new CustomerDetails(name, phone, email, poBox, address, city, tin, vrn, code);
    }

    // P.O. Box, street and city on one line, e.g. for a delivery address.
    public String fullAddress() {
        String joined = Stream.of(poBox, address, city)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        return joined.isEmpty() ? null : joined;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
