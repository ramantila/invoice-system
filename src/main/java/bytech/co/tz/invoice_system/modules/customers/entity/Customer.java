package bytech.co.tz.invoice_system.modules.customers.entity;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

// A saved customer. Proformas and invoices copy these details when created,
// so editing a customer later never changes an existing document.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "customers")
public class Customer extends CreatedAtUpdatedAtExtender {
    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    // The "Customer ID" on documents, also used in delivery note numbers. Unique among active customers.
    @Column(name = "code", nullable = false, length = 10)
    private String code;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "email")
    private String email;

    @Column(name = "po_box", length = 50)
    private String poBox;

    // Plot no. / street.
    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    // City, country.
    @Column(name = "city", length = 100)
    private String city;

    // Taxpayer Identification Number.
    @Column(name = "tin", length = 30)
    private String tin;

    // VAT Registration Number.
    @Column(name = "vrn", length = 30)
    private String vrn;

    // Lets a customer be taken out of circulation without deleting it.
    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
