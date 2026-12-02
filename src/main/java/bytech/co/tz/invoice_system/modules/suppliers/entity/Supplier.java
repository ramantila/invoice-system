package bytech.co.tz.invoice_system.modules.suppliers.entity;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

// A saved supplier. LPOs copy these details when created, so editing a
// supplier later never changes an existing LPO.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "suppliers")
public class Supplier extends CreatedAtUpdatedAtExtender {
    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    // Optional short code; unique among active suppliers when set.
    @Column(name = "code", length = 10)
    private String code;

    // Our usual contact at the supplier.
    @Column(name = "contact_person")
    private String contactPerson;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "email")
    private String email;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    // Taxpayer Identification Number.
    @Column(name = "tin", length = 30)
    private String tin;

    // Lets a supplier be taken out of circulation without deleting it.
    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
