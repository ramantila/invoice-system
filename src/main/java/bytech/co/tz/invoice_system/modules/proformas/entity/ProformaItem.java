package bytech.co.tz.invoice_system.modules.proformas.entity;

import bytech.co.tz.invoice_system.common.document.LineItem;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "proforma_items")
public class ProformaItem extends LineItem {
    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proforma_id", nullable = false)
    private Proforma proforma;

    // Line discount given as a percentage of quantity × unit price; null when a fixed amount was given.
    @Column(name = "discount_percent", precision = 5, scale = 2)
    private BigDecimal discountPercent;

    // Amount taken off this line; line_total is already net of it.
    @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2,
            columnDefinition = "numeric(15,2) default 0 not null")
    @lombok.Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO.setScale(2);
}
