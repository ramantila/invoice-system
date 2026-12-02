package bytech.co.tz.invoice_system.modules.users.repository;

import bytech.co.tz.invoice_system.modules.users.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    // Roles load in batches; fetching the collection here would make Hibernate page in memory.
    @EntityGraph(attributePaths = "store")
    Page<User> findAllByDeletedAtIsNull(Pageable pageable);

    @EntityGraph(attributePaths = {"store", "roles"})
    Optional<User> findByIdAndDeletedAtIsNull(UUID id);

    // Backs AuthService#login.
    @EntityGraph(attributePaths = {"store", "roles"})
    Optional<User> findByUsernameIgnoreCaseAndDeletedAtIsNull(String username);

    boolean existsByUsernameIgnoreCaseAndDeletedAtIsNull(String username);

    boolean existsByUsernameIgnoreCaseAndDeletedAtIsNullAndIdNot(String username, UUID id);

    boolean existsByPhoneAndDeletedAtIsNull(String phone);

    boolean existsByPhoneAndDeletedAtIsNullAndIdNot(String phone, UUID id);

    // Backs StoreService#delete's "still has users" guard.
    boolean existsByStore_IdAndDeletedAtIsNull(UUID storeId);

    // Backs RoleService#delete's "still assigned to a user" guard.
    boolean existsByRoles_IdAndDeletedAtIsNull(UUID roleId);
}
