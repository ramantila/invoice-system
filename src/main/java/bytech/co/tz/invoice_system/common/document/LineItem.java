package bytech.co.tz.invoice_system.common.document;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import bytech.co.tz.invoice_system.modules.products.entity.Product;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

// One priced line on a proforma or invoice. Code, description and unit are
// copied from the product so the document doesn't change if the product does.
@Getter
@Setter
@SuperBuilder
@MappedSuperclass
@AllArgsConstructor
@NoArgsConstructor
public abstract class LineItem extends CreatedAtUpdatedAtExtender {
    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "product_code", nullable = false, length = 50)
    private String productCode;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "unit", nullable = false, length = 30)
    private String unit;

    @Column(name = "quantity", nullable = false, precision = 15, scale = 2)
    private BigDecimal quantity;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal lineTotal;

    // Printed under the line as "S/N: ...".
    @Column(name = "serial_numbers", columnDefinition = "TEXT")
    private String serialNumbers;

    public void copyFrom(DocumentLineResolver.ResolvedLine line) {
        this.lineNumber = line.lineNumber();
        this.product = line.product();
        this.productCode = line.product().getCode();
        this.description = line.description();
        this.unit = line.product().getUnit();
        this.quantity = line.quantity();
        this.unitPrice = line.unitPrice();
        this.lineTotal = line.lineTotal();
        this.serialNumbers = line.serialNumbers();
    }

    public void copyFrom(LineItem other) {
        this.lineNumber = other.lineNumber;
        this.product = other.product;
        this.productCode = other.productCode;
        this.description = other.description;
        this.unit = other.unit;
        this.quantity = other.quantity;
        this.unitPrice = other.unitPrice;
        this.lineTotal = other.lineTotal;
        this.serialNumbers = other.serialNumbers;
    }
}
