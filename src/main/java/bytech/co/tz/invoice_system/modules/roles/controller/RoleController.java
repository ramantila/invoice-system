package bytech.co.tz.invoice_system.modules.roles.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.roles.payload.RoleRequest;
import bytech.co.tz.invoice_system.modules.roles.response.RoleResponse;
import bytech.co.tz.invoice_system.modules.roles.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Tag(name = "Roles", description = "Role management API (RBAC)")
public class RoleController {
    private final RoleService roleService;

    @PreAuthorize("hasAuthority('ROLE_CREATE')")
    @PostMapping
    @Operation(summary = "Create a new role",
            description = "Registers a new role with a set of permissions. Fails with 409 if the name is already " +
                    "used by another active role, or 400 if any permission id is invalid.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Role created"),
            @ApiResponse(responseCode = "400", description = "Validation failed or invalid permission id"),
            @ApiResponse(responseCode = "409", description = "Role name already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<RoleResponse>> create(@Valid @RequestBody RoleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Role created successfully.", HttpStatus.CREATED, roleService.create(request)));
    }

    @PreAuthorize("hasAuthority('ROLE_VIEW')")
    @GetMapping
    @Operation(summary = "List roles",
            description = "Returns all active (non-deleted) roles sorted by name. Pass activeOnly=true to also " +
                    "exclude deactivated roles (used by the user form's role picker). Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Roles returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<RoleResponse>>> findAll(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Roles retrieved successfully.", HttpStatus.OK, roleService.findAll(activeOnly, page, size)));
    }

    @PreAuthorize("hasAuthority('ROLE_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a role by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Role returned"),
            @ApiResponse(responseCode = "404", description = "Role not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<RoleResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Role retrieved successfully.", HttpStatus.OK, roleService.findById(id)));
    }

    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a role",
            description = "Replaces the name, description and permissions of an existing role (active is only " +
                    "changed when sent). Fails with 409 if the new name is already used by another active role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Role updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed or invalid permission id"),
            @ApiResponse(responseCode = "404", description = "Role not found"),
            @ApiResponse(responseCode = "409", description = "Role name already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<RoleResponse>> update(@PathVariable UUID id,
                                                             @Valid @RequestBody RoleRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Role updated successfully.", HttpStatus.OK, roleService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('ROLE_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a role",
            description = "Soft-deletes the role (sets deleted_at). Fails with 409 if it is still assigned to a user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Role deleted"),
            @ApiResponse(responseCode = "404", description = "Role not found"),
            @ApiResponse(responseCode = "409", description = "Role is still assigned to a user"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        roleService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Role deleted successfully.", HttpStatus.OK));
    }
}
