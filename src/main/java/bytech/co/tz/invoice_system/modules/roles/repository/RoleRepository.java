package bytech.co.tz.invoice_system.modules.roles.repository;

import bytech.co.tz.invoice_system.modules.roles.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {
    Page<Role> findAllByDeletedAtIsNull(Pageable pageable);

    Page<Role> findAllByDeletedAtIsNullAndActiveTrue(Pageable pageable);

    Optional<Role> findByIdAndDeletedAtIsNull(UUID id);

    // Backs DataSeeder.
    Optional<Role> findFirstByNameIgnoreCaseAndDeletedAtIsNull(String name);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(String name);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNullAndIdNot(String name, UUID id);
}
