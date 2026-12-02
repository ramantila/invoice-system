package bytech.co.tz.invoice_system.modules.permissions.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.permissions.payload.PermissionRequest;
import bytech.co.tz.invoice_system.modules.permissions.response.PermissionResponse;
import bytech.co.tz.invoice_system.modules.permissions.service.PermissionService;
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
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
@Tag(name = "Permissions", description = "Permission catalog management API")
public class PermissionController {
    private final PermissionService permissionService;

    @PreAuthorize("hasAuthority('PERMISSION_CREATE')")
    @PostMapping
    @Operation(summary = "Create a new permission",
            description = "Registers a new permission. Fails with 409 if the name is already used by another " +
                    "active permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Permission created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "409", description = "Permission name already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PermissionResponse>> create(@Valid @RequestBody PermissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Permission created successfully.", HttpStatus.CREATED, permissionService.create(request)));
    }

    @PreAuthorize("hasAuthority('PERMISSION_VIEW')")
    @GetMapping
    @Operation(summary = "List permissions", description = "Returns all active (non-deleted) permissions sorted by name. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Permissions returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<PermissionResponse>>> findAll(
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Permissions retrieved successfully.", HttpStatus.OK, permissionService.findAll(page, size)));
    }

    @PreAuthorize("hasAuthority('PERMISSION_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a permission by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Permission returned"),
            @ApiResponse(responseCode = "404", description = "Permission not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PermissionResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Permission retrieved successfully.", HttpStatus.OK, permissionService.findById(id)));
    }

    @PreAuthorize("hasAuthority('PERMISSION_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a permission",
            description = "Renames an existing permission. Fails with 409 if the new name is already used by another " +
                    "active permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Permission updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Permission not found"),
            @ApiResponse(responseCode = "409", description = "Permission name already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PermissionResponse>> update(@PathVariable UUID id,
                                                                   @Valid @RequestBody PermissionRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Permission updated successfully.", HttpStatus.OK, permissionService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('PERMISSION_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a permission", description = "Soft-deletes the permission (sets deleted_at).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Permission deleted"),
            @ApiResponse(responseCode = "404", description = "Permission not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        permissionService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Permission deleted successfully.", HttpStatus.OK));
    }
}
