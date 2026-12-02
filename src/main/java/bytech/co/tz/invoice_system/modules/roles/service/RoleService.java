package bytech.co.tz.invoice_system.modules.roles.service;

import bytech.co.tz.invoice_system.modules.permissions.service.PermissionService;
import bytech.co.tz.invoice_system.modules.rolepermissions.service.RolePermissionService;
import bytech.co.tz.invoice_system.modules.roles.entity.Role;
import bytech.co.tz.invoice_system.modules.roles.payload.RoleRequest;
import bytech.co.tz.invoice_system.modules.roles.repository.RoleRepository;
import bytech.co.tz.invoice_system.modules.roles.response.RoleResponse;
import bytech.co.tz.invoice_system.modules.users.repository.UserRepository;
import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final RoleRepository roleRepository;
    private final PermissionService permissionService;
    private final RolePermissionService rolePermissionService;
    private final UserRepository userRepository;

    @Transactional
    public RoleResponse create(RoleRequest request) {
        String name = request.name().trim();

        if (roleRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Role name already exists");
        }

        Role role = Role.builder()
                .name(name)
                .description(trimToNull(request.description()))
                .active(request.active() == null || request.active())
                .build();
        role = roleRepository.save(role);
        rolePermissionService.replacePermissions(role, request.permissionIds());

        return toResponse(role);
    }

    // activeOnly=true is for the user create/edit role picker, so a
    // deactivated role can't be newly assigned.
    @Transactional(readOnly = true)
    public PageResponse<RoleResponse> findAll(boolean activeOnly, int page, int size) {
        Pageable pageable = Paging.of(page, size, Sort.by("name"));
        Page<Role> roles = activeOnly
                ? roleRepository.findAllByDeletedAtIsNullAndActiveTrue(pageable)
                : roleRepository.findAllByDeletedAtIsNull(pageable);
        return PageResponse.of(roles, this::toResponse);
    }

    @Transactional(readOnly = true)
    public RoleResponse findById(UUID id) {
        return toResponse(getActiveRole(id));
    }

    @Transactional
    public RoleResponse update(UUID id, RoleRequest request) {
        Role role = getActiveRole(id);
        String name = request.name().trim();

        if (roleRepository.existsByNameIgnoreCaseAndDeletedAtIsNullAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Role name already exists");
        }

        role.setName(name);
        role.setDescription(trimToNull(request.description()));
        if (request.active() != null) {
            role.setActive(request.active());
        }
        role = roleRepository.save(role);
        rolePermissionService.replacePermissions(role, request.permissionIds());

        return toResponse(role);
    }

    @Transactional
    public void delete(UUID id) {
        Role role = getActiveRole(id);

        if (userRepository.existsByRoles_IdAndDeletedAtIsNull(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Role is still assigned to one or more users");
        }

        rolePermissionService.removeAllForRole(id);
        role.softDelete();
        roleRepository.save(role);
    }

    public Role getActiveRole(UUID id) {
        return roleRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public RoleResponse toResponse(Role role) {
        return new RoleResponse(
                role.getId(),
                role.getName(),
                role.getDescription(),
                role.isActive(),
                rolePermissionService.findPermissionsOfRole(role.getId())
                        .stream()
                        .map(permissionService::toResponse)
                        .toList()
        );
    }
}
