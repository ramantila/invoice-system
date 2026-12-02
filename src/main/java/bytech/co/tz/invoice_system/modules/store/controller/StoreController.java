package bytech.co.tz.invoice_system.modules.store.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.store.payload.StoreRequest;
import bytech.co.tz.invoice_system.modules.store.response.StoreResponse;
import bytech.co.tz.invoice_system.modules.store.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stores")
@RequiredArgsConstructor
@Tag(name = "Stores", description = "Store management API")
public class StoreController {
    private final StoreService storeService;

    @PreAuthorize("hasAuthority('STORE_CREATE')")
    @PostMapping
    @Operation(summary = "Create a new store", description = "Registers a new store.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Store created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<StoreResponse>> create(@Valid @RequestBody StoreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Store created successfully.", HttpStatus.CREATED, storeService.create(request)));
    }

    @PreAuthorize("hasAuthority('STORE_VIEW')")
    @GetMapping
    @Operation(summary = "List stores", description = "Returns all active (non-deleted) stores sorted by name. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stores returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<StoreResponse>>> findAll(
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Stores retrieved successfully.", HttpStatus.OK, storeService.findAll(page, size)));
    }

    @PreAuthorize("hasAuthority('STORE_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a store by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Store returned"),
            @ApiResponse(responseCode = "404", description = "Store not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<StoreResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Store retrieved successfully.", HttpStatus.OK, storeService.findById(id)));
    }

    @PreAuthorize("hasAuthority('STORE_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a store", description = "Replaces the name of an existing store.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Store updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Store not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<StoreResponse>> update(@PathVariable UUID id,
                                                               @Valid @RequestBody StoreRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Store updated successfully.", HttpStatus.OK, storeService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('STORE_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a store",
            description = "Soft-deletes the store (sets deleted_at). Fails with 409 if it still has users or stock records.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Store deleted"),
            @ApiResponse(responseCode = "404", description = "Store not found"),
            @ApiResponse(responseCode = "409", description = "Store still has users or stock records"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        storeService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Store deleted successfully.", HttpStatus.OK));
    }
}
