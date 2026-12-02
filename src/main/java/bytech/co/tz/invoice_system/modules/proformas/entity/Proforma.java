package bytech.co.tz.invoice_system.modules.proformas.entity;

import bytech.co.tz.invoice_system.common.document.SalesDocument;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// A quotation. It never moves stock; converting it creates an invoice.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "proformas")
public class Proforma extends SalesDocument {
    @Id
    @UuidGenerator
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    @Builder.Default
    private ProformaStatus status = ProformaStatus.DRAFT;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @OneToMany(mappedBy = "proforma", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    @Builder.Default
    private List<ProformaItem> items = new ArrayList<>();
}
