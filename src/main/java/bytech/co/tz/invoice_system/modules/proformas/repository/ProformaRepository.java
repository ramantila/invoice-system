package bytech.co.tz.invoice_system.modules.proformas.repository;

import bytech.co.tz.invoice_system.modules.proformas.entity.Proforma;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProformaRepository extends JpaRepository<Proforma, UUID>, JpaSpecificationExecutor<Proforma> {
    // To-one associations only: fetching a collection would make Hibernate page in memory.
    @EntityGraph(attributePaths = "store")
    Page<Proforma> findAll(Specification<Proforma> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"store", "items"})
    Optional<Proforma> findByIdAndDeletedAtIsNull(UUID id);

    // No entity graph: Postgres can't lock rows of an outer-joined collection.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Proforma> findWithLockByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Proforma> findWithLockByNumberIgnoreCaseAndDeletedAtIsNull(String number);
}
