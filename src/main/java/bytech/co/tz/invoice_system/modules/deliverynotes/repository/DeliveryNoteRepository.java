package bytech.co.tz.invoice_system.modules.deliverynotes.repository;

import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNote;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeliveryNoteRepository extends JpaRepository<DeliveryNote, UUID>, JpaSpecificationExecutor<DeliveryNote> {
    // To-one associations only: fetching a collection would make Hibernate page in memory.
    @EntityGraph(attributePaths = {"invoice", "store"})
    Page<DeliveryNote> findAll(Specification<DeliveryNote> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"invoice", "store", "items", "items.invoiceItem"})
    Optional<DeliveryNote> findByIdAndDeletedAtIsNull(UUID id);

    // No entity graph: Postgres can't lock rows of an outer-joined collection.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DeliveryNote> findWithLockByIdAndDeletedAtIsNull(UUID id);

    // Backs InvoiceService#cancel.
    List<DeliveryNote> findAllByInvoice_IdAndStatusAndDeletedAtIsNull(UUID invoiceId, DeliveryNoteStatus status);

    boolean existsByInvoice_IdAndStatusAndDeletedAtIsNull(UUID invoiceId, DeliveryNoteStatus status);
}
