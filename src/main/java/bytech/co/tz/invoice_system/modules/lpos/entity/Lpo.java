package bytech.co.tz.invoice_system.modules.lpos.entity;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import bytech.co.tz.invoice_system.modules.store.entity.Store;
import bytech.co.tz.invoice_system.modules.suppliers.entity.Supplier;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Local Purchase Order: goods we buy from a supplier. Receiving it adds the goods to the store's stock.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "lpos")
public class Lpo extends CreatedAtUpdatedAtExtender {
    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "number", nullable = false, unique = true, length = 30, updatable = false)
    private String number;

    // The store the goods are received into.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    @Builder.Default
    private LpoStatus status = LpoStatus.DRAFT;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    // ISO code, e.g. TZS or USD.
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    // The supplier's quotation or another reference.
    @Column(name = "quotation_reference", length = 100)
    private String quotationReference;

    // Buyer block: us.
    @Column(name = "buyer_name", nullable = false)
    private String buyerName;

    @Column(name = "buyer_address", columnDefinition = "TEXT")
    private String buyerAddress;

    // "Tel / Email" on the template.
    @Column(name = "buyer_contact")
    private String buyerContact;

    @Embedded
    private SupplierDetails supplier;

    // The saved supplier the details were copied from; null when typed in on the LPO.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier linkedSupplier;

    @Column(name = "terms", columnDefinition = "TEXT")
    private String terms;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount;

    // Procurement officer.
    @Column(name = "prepared_by")
    private String preparedBy;

    // Managing Director / CFO.
    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    // When the last outstanding goods arrived.
    @Column(name = "received_at")
    private Instant receivedAt;

    @OneToMany(mappedBy = "lpo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    @Builder.Default
    private List<LpoItem> items = new ArrayList<>();
}
