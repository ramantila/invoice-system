package bytech.co.tz.invoice_system.modules.store.repository;

import bytech.co.tz.invoice_system.modules.store.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface StoreRepository extends JpaRepository<Store, UUID> {
    Page<Store> findAllByDeletedAtIsNull(Pageable pageable);

    Optional<Store> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByCodeIgnoreCaseAndDeletedAtIsNull(String code);

    boolean existsByCodeIgnoreCaseAndDeletedAtIsNullAndIdNot(String code, UUID id);

    // Backs DataSeeder.
    Optional<Store> findFirstByNameIgnoreCaseAndDeletedAtIsNull(String name);
}
