package bytech.co.tz.invoice_system.modules.deliverynotes.entity;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import bytech.co.tz.invoice_system.modules.invoices.entity.Invoice;
import bytech.co.tz.invoice_system.modules.store.entity.Store;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Goods sent out against an invoice. An invoice can be delivered in several notes.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "delivery_notes")
public class DeliveryNote extends CreatedAtUpdatedAtExtender {
    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "number", nullable = false, unique = true, length = 60, updatable = false)
    private String number;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    // The store the goods leave from (the invoice's store).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    @Builder.Default
    private DeliveryNoteStatus status = DeliveryNoteStatus.PENDING;

    @Column(name = "delivery_address", columnDefinition = "TEXT")
    private String deliveryAddress;

    // The customer's purchase order number ("Your Order No.").
    @Column(name = "customer_order_number", length = 100)
    private String customerOrderNumber;

    @Column(name = "delivery_date")
    private LocalDate deliveryDate;

    // Who receives the goods at the customer, and their phone.
    @Column(name = "attention")
    private String attention;

    @Column(name = "attention_phone", length = 20)
    private String attentionPhone;

    // Our person handling the delivery, and their phone.
    @Column(name = "contact_person")
    private String contactPerson;

    @Column(name = "contact_phone", length = 20)
    private String contactPhone;

    @Column(name = "prepared_by")
    private String preparedBy;

    @Column(name = "authorised_by")
    private String authorisedBy;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    // Warranty period chosen on the note: 12, 24 or 36 months.
    @Column(name = "warranty_months")
    private Integer warrantyMonths;

    // Date the note was generated + warranty months.
    @Column(name = "warranty_expiry_date")
    private LocalDate warrantyExpiryDate;

    // Next service due: 3 months after the note was generated, then 3 months after
    // each service done (see ServiceRecord).
    @Column(name = "service_date")
    private LocalDate serviceDate;

    // The day the last service was done; null until the first one.
    @Column(name = "last_service_date")
    private LocalDate lastServiceDate;

    // Name of the person who signed for the goods.
    @Column(name = "received_by")
    private String receivedBy;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @OneToMany(mappedBy = "deliveryNote", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    @Builder.Default
    private List<DeliveryNoteItem> items = new ArrayList<>();
}
