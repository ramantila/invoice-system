package bytech.co.tz.invoice_system.modules.permissions.repository;

import bytech.co.tz.invoice_system.modules.permissions.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, UUID> {
    // Backs DataSeeder.
    List<Permission> findAllByDeletedAtIsNullOrderByNameAsc();

    Page<Permission> findAllByDeletedAtIsNull(Pageable pageable);

    Optional<Permission> findByIdAndDeletedAtIsNull(UUID id);

    List<Permission> findAllByIdInAndDeletedAtIsNull(Collection<UUID> ids);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(String name);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNullAndIdNot(String name, UUID id);
}
