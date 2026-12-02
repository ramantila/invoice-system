package bytech.co.tz.invoice_system.modules.suppliers.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.suppliers.payload.SupplierRequest;
import bytech.co.tz.invoice_system.modules.suppliers.response.SupplierResponse;
import bytech.co.tz.invoice_system.modules.suppliers.service.SupplierService;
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
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@Tag(name = "Suppliers", description = "Saved suppliers to pick on LPOs")
public class SupplierController {
    private final SupplierService supplierService;

    @PreAuthorize("hasAuthority('SUPPLIER_CREATE')")
    @PostMapping
    @Operation(summary = "Create a new supplier",
            description = "Registers a supplier. The code is optional; fails with 409 if it is already used by " +
                    "another active supplier.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Supplier created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "409", description = "Supplier code already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<SupplierResponse>> create(@Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Supplier created successfully.", HttpStatus.CREATED, supplierService.create(request)));
    }

    @PreAuthorize("hasAuthority('SUPPLIER_VIEW')")
    @GetMapping
    @Operation(summary = "List suppliers",
            description = "Returns active (non-deleted) suppliers sorted by name. search matches name, code, contact " +
                    "person, phone or TIN; activeOnly=true also excludes deactivated suppliers. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Suppliers returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<SupplierResponse>>> findAll(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Suppliers retrieved successfully.", HttpStatus.OK,
                supplierService.findAll(search, activeOnly, page, size)));
    }

    @PreAuthorize("hasAuthority('SUPPLIER_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a supplier by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier returned"),
            @ApiResponse(responseCode = "404", description = "Supplier not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<SupplierResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Supplier retrieved successfully.", HttpStatus.OK, supplierService.findById(id)));
    }

    @PreAuthorize("hasAuthority('SUPPLIER_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a supplier",
            description = "Replaces the supplier's details (active is only changed when sent). Existing LPOs keep " +
                    "the details they were created with. Fails with 409 if the new code is taken.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Supplier not found"),
            @ApiResponse(responseCode = "409", description = "Supplier code already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<SupplierResponse>> update(@PathVariable UUID id,
                                                                 @Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Supplier updated successfully.", HttpStatus.OK, supplierService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('SUPPLIER_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a supplier",
            description = "Soft-deletes the supplier (sets deleted_at). Existing LPOs keep their copy of the details.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier deleted"),
            @ApiResponse(responseCode = "404", description = "Supplier not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        supplierService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Supplier deleted successfully.", HttpStatus.OK));
    }
}
