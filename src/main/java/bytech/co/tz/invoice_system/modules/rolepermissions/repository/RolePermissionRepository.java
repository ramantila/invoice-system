package bytech.co.tz.invoice_system.modules.rolepermissions.repository;

import bytech.co.tz.invoice_system.modules.rolepermissions.entity.RolePermission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {
    @EntityGraph(attributePaths = {"role", "permission"})
    Page<RolePermission> findAllByDeletedAtIsNullAndRole_DeletedAtIsNullAndPermission_DeletedAtIsNull(Pageable pageable);

    @EntityGraph(attributePaths = {"role", "permission"})
    Page<RolePermission> findAllByRole_IdAndDeletedAtIsNullAndPermission_DeletedAtIsNull(UUID roleId, Pageable pageable);

    @EntityGraph(attributePaths = {"role", "permission"})
    List<RolePermission> findAllByRole_IdAndDeletedAtIsNullAndPermission_DeletedAtIsNull(UUID roleId);

    @EntityGraph(attributePaths = {"role", "permission"})
    Optional<RolePermission> findByIdAndDeletedAtIsNull(UUID id);

    // Backs AuthService#login: every active permission granted by any of the user's roles.
    @EntityGraph(attributePaths = "permission")
    List<RolePermission> findAllByRole_IdInAndDeletedAtIsNullAndPermission_DeletedAtIsNull(Collection<UUID> roleIds);

    // Includes rows whose permission was soft-deleted, so RolePermissionService
    // can tidy them up when a role's permissions are replaced or the role is deleted.
    List<RolePermission> findAllByRole_IdAndDeletedAtIsNull(UUID roleId);

    boolean existsByRole_IdAndPermission_IdAndDeletedAtIsNull(UUID roleId, UUID permissionId);
}
