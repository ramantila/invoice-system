package bytech.co.tz.invoice_system.modules.invoices.repository;

import bytech.co.tz.invoice_system.modules.invoices.entity.Invoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID>, JpaSpecificationExecutor<Invoice> {
    // To-one associations only: fetching a collection would make Hibernate page in memory.
    @EntityGraph(attributePaths = {"store", "proforma"})
    Page<Invoice> findAll(Specification<Invoice> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"store", "items", "proforma"})
    Optional<Invoice> findByIdAndDeletedAtIsNull(UUID id);

    @EntityGraph(attributePaths = {"store", "items", "proforma"})
    Optional<Invoice> findByNumberIgnoreCaseAndDeletedAtIsNull(String number);

    // No entity graph: Postgres can't lock rows of an outer-joined collection.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Invoice> findWithLockByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Invoice> findWithLockByNumberIgnoreCaseAndDeletedAtIsNull(String number);

    // Backs ProformaService: which invoice each proforma was converted into.
    List<Invoice> findAllByProforma_IdInAndDeletedAtIsNull(Collection<UUID> proformaIds);
}
