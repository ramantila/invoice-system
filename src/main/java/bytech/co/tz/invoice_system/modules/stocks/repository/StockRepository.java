package bytech.co.tz.invoice_system.modules.stocks.repository;

import bytech.co.tz.invoice_system.modules.stocks.entity.Stock;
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
public interface StockRepository extends JpaRepository<Stock, UUID>, JpaSpecificationExecutor<Stock> {
    @EntityGraph(attributePaths = {"store", "product"})
    Page<Stock> findAll(Specification<Stock> spec, Pageable pageable);

    // Backs StockService#requireAvailable.
    @EntityGraph(attributePaths = {"store", "product"})
    List<Stock> findAllByStore_IdAndDeletedAtIsNull(UUID storeId);

    @EntityGraph(attributePaths = {"store", "product"})
    Optional<Stock> findByIdAndDeletedAtIsNull(UUID id);

    // Row lock for quantity changes, so two concurrent adjustments can't
    // both read the old quantity and overwrite each other.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"store", "product"})
    Optional<Stock> findWithLockByIdAndDeletedAtIsNull(UUID id);

    // Backs StockService#deduct (delivery notes).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findWithLockByStore_IdAndProduct_IdAndDeletedAtIsNull(UUID storeId, UUID productId);

    boolean existsByStore_IdAndProduct_IdAndDeletedAtIsNull(UUID storeId, UUID productId);

    // Backs StoreService#delete's "still has stock" guard.
    boolean existsByStore_IdAndDeletedAtIsNull(UUID storeId);

    // Backs ProductService#delete's "still has stock" guard.
    boolean existsByProduct_IdAndDeletedAtIsNull(UUID productId);
}
