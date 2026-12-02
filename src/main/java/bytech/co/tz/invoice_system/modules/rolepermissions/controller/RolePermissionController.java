package bytech.co.tz.invoice_system.modules.rolepermissions.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.rolepermissions.payload.RolePermissionRequest;
import bytech.co.tz.invoice_system.modules.rolepermissions.response.RolePermissionResponse;
import bytech.co.tz.invoice_system.modules.rolepermissions.service.RolePermissionService;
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
@RequestMapping("/api/v1/role-permissions")
@RequiredArgsConstructor
@Tag(name = "Role Permissions", description = "Assigns permissions to roles")
public class RolePermissionController {
    private final RolePermissionService rolePermissionService;

    @PreAuthorize("hasAuthority('ROLE_PERMISSION_CREATE')")
    @PostMapping
    @Operation(summary = "Assign a permission to a role",
            description = "Fails with 404 if the role or permission does not exist, and 409 if the role already " +
                    "has this permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Role permission created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Role or permission not found"),
            @ApiResponse(responseCode = "409", description = "Permission already assigned to this role"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<RolePermissionResponse>> create(@Valid @RequestBody RolePermissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Role permission created successfully.", HttpStatus.CREATED,
                        rolePermissionService.create(request)));
    }

    @PreAuthorize("hasAuthority('ROLE_PERMISSION_VIEW')")
    @GetMapping
    @Operation(summary = "List role permissions",
            description = "Returns all active role-permission assignments, sorted by role then permission name. " +
                    "Pass roleId to list only one role's permissions. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Role permissions returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<RolePermissionResponse>>> findAll(
            @RequestParam(required = false) UUID roleId,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Role permissions retrieved successfully.", HttpStatus.OK,
                rolePermissionService.findAll(roleId, page, size)));
    }

    @PreAuthorize("hasAuthority('ROLE_PERMISSION_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a role permission by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Role permission returned"),
            @ApiResponse(responseCode = "404", description = "Role permission not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<RolePermissionResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Role permission retrieved successfully.", HttpStatus.OK,
                rolePermissionService.findById(id)));
    }

    @PreAuthorize("hasAuthority('ROLE_PERMISSION_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a permission from a role", description = "Soft-deletes the assignment (sets deleted_at).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Role permission deleted"),
            @ApiResponse(responseCode = "404", description = "Role permission not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        rolePermissionService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Role permission deleted successfully.", HttpStatus.OK));
    }
}
