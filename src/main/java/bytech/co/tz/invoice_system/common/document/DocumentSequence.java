package bytech.co.tz.invoice_system.common.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Last number handed out per prefix and year, e.g. id "INV-2026", lastNumber 41.
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "document_sequences")
public class DocumentSequence {
    @Id
    @Column(name = "id", length = 30)
    private String id;

    @Column(name = "last_number", nullable = false)
    private long lastNumber;
}
