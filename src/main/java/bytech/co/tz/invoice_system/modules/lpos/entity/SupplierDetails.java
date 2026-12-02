package bytech.co.tz.invoice_system.modules.lpos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// The vendor / supplier block of an LPO.
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SupplierDetails {
    @Column(name = "supplier_name", nullable = false)
    private String name;

    @Column(name = "supplier_address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "supplier_phone", length = 20)
    private String phone;

    @Column(name = "supplier_email")
    private String email;
}
