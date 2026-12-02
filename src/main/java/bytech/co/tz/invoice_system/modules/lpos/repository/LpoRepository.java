package bytech.co.tz.invoice_system.modules.lpos.repository;

import bytech.co.tz.invoice_system.modules.lpos.entity.Lpo;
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
public interface LpoRepository extends JpaRepository<Lpo, UUID>, JpaSpecificationExecutor<Lpo> {
    // To-one associations only: fetching a collection would make Hibernate page in memory.
    @EntityGraph(attributePaths = "store")
    Page<Lpo> findAll(Specification<Lpo> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"store", "items"})
    Optional<Lpo> findByIdAndDeletedAtIsNull(UUID id);

    // No entity graph: Postgres can't lock rows of an outer-joined collection.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Lpo> findWithLockByIdAndDeletedAtIsNull(UUID id);
}
