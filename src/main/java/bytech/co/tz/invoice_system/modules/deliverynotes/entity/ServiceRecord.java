package bytech.co.tz.invoice_system.modules.deliverynotes.entity;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.util.UUID;

// One service done on the goods of a delivery note. Recording it moves the
// note's next service date 3 months on from the day it was done.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "delivery_note_services")
public class ServiceRecord extends CreatedAtUpdatedAtExtender {
    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_note_id", nullable = false)
    private DeliveryNote deliveryNote;

    // The day the service was done.
    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    // The service date the note had when this one was done (when it was due).
    @Column(name = "due_date")
    private LocalDate dueDate;

    // serviceDate + 3 months; the note's new service date.
    @Column(name = "next_service_date", nullable = false)
    private LocalDate nextServiceDate;

    // Technician who did the service.
    @Column(name = "serviced_by")
    private String servicedBy;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
}
