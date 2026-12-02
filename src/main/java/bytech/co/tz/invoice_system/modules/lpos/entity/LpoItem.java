package bytech.co.tz.invoice_system.modules.lpos.entity;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import bytech.co.tz.invoice_system.modules.products.entity.Product;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

// One line of an LPO. Code, description and unit are copied from the product.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "lpo_items")
public class LpoItem extends CreatedAtUpdatedAtExtender {
    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lpo_id", nullable = false)
    private Lpo lpo;

    // "S/N" on the template.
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

    // How much has arrived and gone into stock so far.
    @Column(name = "received_quantity", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal receivedQuantity = BigDecimal.ZERO.setScale(2);

    public BigDecimal remainingQuantity() {
        return quantity.subtract(receivedQuantity);
    }
}
