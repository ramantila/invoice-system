package bytech.co.tz.invoice_system.modules.stocks.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.stocks.payload.StockAdjustRequest;
import bytech.co.tz.invoice_system.modules.stocks.payload.StockRequest;
import bytech.co.tz.invoice_system.modules.stocks.payload.StockUpdateRequest;
import bytech.co.tz.invoice_system.modules.stocks.response.StockResponse;
import bytech.co.tz.invoice_system.modules.stocks.service.StockService;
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
@RequestMapping("/api/v1/stocks")
@RequiredArgsConstructor
@Tag(name = "Stocks", description = "Product stock per store")
public class StockController {
    private final StockService stockService;

    @PreAuthorize("hasAuthority('STOCK_CREATE')")
    @PostMapping
    @Operation(summary = "Create a stock record",
            description = "Starts tracking a product in a store with an opening quantity. Fails with 404 if the " +
                    "store or product does not exist, 400 if the product is deactivated, and 409 if the store " +
                    "already tracks this product.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Stock created"),
            @ApiResponse(responseCode = "400", description = "Validation failed or product deactivated"),
            @ApiResponse(responseCode = "404", description = "Store or product not found"),
            @ApiResponse(responseCode = "409", description = "Stock record already exists for this store and product"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<StockResponse>> create(@Valid @RequestBody StockRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Stock created successfully.", HttpStatus.CREATED, stockService.create(request)));
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @GetMapping
    @Operation(summary = "List stock",
            description = "Returns active stock records sorted by store then product name. Filter with storeId " +
                    "and/or productId; pass lowStockOnly=true to list only items at or below their reorder level. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<StockResponse>>> findAll(
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) UUID productId,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Stock retrieved successfully.", HttpStatus.OK,
                stockService.findAll(storeId, productId, lowStockOnly, page, size)));
    }

    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a stock record by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock returned"),
            @ApiResponse(responseCode = "404", description = "Stock not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<StockResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Stock retrieved successfully.", HttpStatus.OK, stockService.findById(id)));
    }

    @PreAuthorize("hasAuthority('STOCK_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Set a stock quantity",
            description = "Sets the quantity and reorder level directly, e.g. after a physical stock count.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Stock not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<StockResponse>> update(@PathVariable UUID id,
                                                              @Valid @RequestBody StockUpdateRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Stock updated successfully.", HttpStatus.OK, stockService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('STOCK_UPDATE')")
    @PatchMapping("/{id}/adjust")
    @Operation(summary = "Add or remove stock",
            description = "Adds change to the quantity (negative removes). Fails with 400 if the result would be " +
                    "below zero.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock adjusted"),
            @ApiResponse(responseCode = "400", description = "Validation failed or not enough stock"),
            @ApiResponse(responseCode = "404", description = "Stock not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<StockResponse>> adjust(@PathVariable UUID id,
                                                              @Valid @RequestBody StockAdjustRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Stock adjusted successfully.", HttpStatus.OK, stockService.adjust(id, request)));
    }

    @PreAuthorize("hasAuthority('STOCK_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a stock record", description = "Soft-deletes the record (sets deleted_at).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock deleted"),
            @ApiResponse(responseCode = "404", description = "Stock not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        stockService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Stock deleted successfully.", HttpStatus.OK));
    }
}
