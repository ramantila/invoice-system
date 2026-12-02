package bytech.co.tz.invoice_system.modules.invoices.entity;

import bytech.co.tz.invoice_system.common.document.SalesDocument;
import bytech.co.tz.invoice_system.modules.proformas.entity.Proforma;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "invoices")
public class Invoice extends SalesDocument {
    @Id
    @UuidGenerator
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    @Builder.Default
    private InvoiceStatus status = InvoiceStatus.DRAFT;

    @Column(name = "due_date")
    private LocalDate dueDate;

    // Set when the invoice was created by converting a proforma.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proforma_id")
    private Proforma proforma;

    // The customer's LPO (purchase order) number this invoice bills against.
    @Column(name = "lpo_number", length = 100)
    private String lpoNumber;

    // Details of the uploaded LPO PDF (the bytes are in InvoiceLpoFile); null when none is uploaded.
    @Column(name = "lpo_file_name")
    private String lpoFileName;

    @Column(name = "lpo_file_size")
    private Long lpoFileSize;

    @Column(name = "lpo_file_uploaded_at")
    private Instant lpoFileUploadedAt;

    // True when the goods were taken out of stock as the invoice was created from a proforma.
    // Delivering such an invoice doesn't deduct again; editing, cancelling or deleting it
    // puts the stock back. False for invoices whose stock is deducted on delivery.
    @Column(name = "stock_deducted", nullable = false, columnDefinition = "boolean default false not null")
    @Builder.Default
    private boolean stockDeducted = false;

    @Column(name = "paid_at")
    private Instant paidAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    @Builder.Default
    private List<InvoiceItem> items = new ArrayList<>();
}
