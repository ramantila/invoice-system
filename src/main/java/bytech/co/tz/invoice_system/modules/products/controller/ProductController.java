package bytech.co.tz.invoice_system.modules.products.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.products.payload.ProductRequest;
import bytech.co.tz.invoice_system.modules.products.response.ProductResponse;
import bytech.co.tz.invoice_system.modules.products.service.ProductService;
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
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog management API")
public class ProductController {
    private final ProductService productService;

    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    @PostMapping
    @Operation(summary = "Create a new product",
            description = "Registers a new product. Fails with 409 if the code is already used by another active product.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Product created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "409", description = "Product code already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Product created successfully.", HttpStatus.CREATED, productService.create(request)));
    }

    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    @GetMapping
    @Operation(summary = "List products",
            description = "Returns all active (non-deleted) products sorted by name. Pass activeOnly=true to also " +
                    "exclude deactivated products. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Products returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<ProductResponse>>> findAll(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Products retrieved successfully.", HttpStatus.OK, productService.findAll(activeOnly, page, size)));
    }

    @PreAuthorize("hasAuthority('PRODUCT_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a product by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product returned"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<ProductResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Product retrieved successfully.", HttpStatus.OK, productService.findById(id)));
    }

    @PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a product",
            description = "Replaces the details of an existing product (active is only changed when sent). Fails " +
                    "with 409 if the new code is already used by another active product.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "409", description = "Product code already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<ProductResponse>> update(@PathVariable UUID id,
                                                                @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Product updated successfully.", HttpStatus.OK, productService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('PRODUCT_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product",
            description = "Soft-deletes the product (sets deleted_at). Fails with 409 if it still has stock records.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product deleted"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "409", description = "Product still has stock records"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        productService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Product deleted successfully.", HttpStatus.OK));
    }
}
