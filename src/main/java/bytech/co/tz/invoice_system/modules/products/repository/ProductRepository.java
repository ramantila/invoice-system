package bytech.co.tz.invoice_system.modules.products.repository;

import bytech.co.tz.invoice_system.modules.products.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {
    Page<Product> findAllByDeletedAtIsNull(Pageable pageable);

    Page<Product> findAllByDeletedAtIsNullAndActiveTrue(Pageable pageable);

    Optional<Product> findByIdAndDeletedAtIsNull(UUID id);

    // Serialises creating a product's first stock record in a store (StockService#receive).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findWithLockById(UUID id);

    boolean existsByCodeIgnoreCaseAndDeletedAtIsNull(String code);

    boolean existsByCodeIgnoreCaseAndDeletedAtIsNullAndIdNot(String code, UUID id);
}
