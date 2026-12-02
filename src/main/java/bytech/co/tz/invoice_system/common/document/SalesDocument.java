package bytech.co.tz.invoice_system.common.document;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import bytech.co.tz.invoice_system.modules.customers.entity.Customer;
import bytech.co.tz.invoice_system.modules.store.entity.Store;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;

// Fields shared by proformas and invoices: number, store, customer and totals.
@Getter
@Setter
@SuperBuilder
@MappedSuperclass
@AllArgsConstructor
@NoArgsConstructor
public abstract class SalesDocument extends CreatedAtUpdatedAtExtender {
    @Column(name = "number", nullable = false, unique = true, length = 30, updatable = false)
    private String number;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Embedded
    private CustomerDetails customer;

    // The saved customer the details were copied from; null when typed in on the document.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer linkedCustomer;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "subtotal", nullable = false, precision = 15, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal discountAmount;

    // Set when the discount was given as a percentage, e.g. 5.00 for 5%; discount_amount
    // holds the resulting amount. Null when a fixed discount amount was given.
    @Column(name = "discount_percent", precision = 5, scale = 2)
    private BigDecimal discountPercent;

    // Percentage, e.g. 18.00 for 18% VAT.
    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Column(name = "tax_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount;

    public void applyAmounts(DocumentAmounts amounts) {
        this.subtotal = amounts.subtotal();
        this.discountAmount = amounts.discountAmount();
        this.taxRate = amounts.taxRate();
        this.taxAmount = amounts.taxAmount();
        this.totalAmount = amounts.totalAmount();
    }

    public DocumentAmounts amounts() {
        return new DocumentAmounts(subtotal, discountAmount, taxRate, taxAmount, totalAmount);
    }
}
