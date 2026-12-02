package bytech.co.tz.invoice_system.modules.lpos.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.lpos.entity.LpoStatus;
import bytech.co.tz.invoice_system.modules.lpos.payload.LpoApproveRequest;
import bytech.co.tz.invoice_system.modules.lpos.payload.LpoReceiveRequest;
import bytech.co.tz.invoice_system.modules.lpos.payload.LpoRequest;
import bytech.co.tz.invoice_system.modules.lpos.response.LpoResponse;
import bytech.co.tz.invoice_system.modules.lpos.service.LpoService;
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
@RequestMapping("/api/v1/lpos")
@RequiredArgsConstructor
@Tag(name = "LPOs", description = "Local purchase orders: buying stock from suppliers")
public class LpoController {
    private final LpoService lpoService;

    @PreAuthorize("hasAuthority('LPO_CREATE')")
    @PostMapping
    @Operation(summary = "Create an LPO",
            description = "Creates a DRAFT purchase order. Pick a saved supplier with supplierId or type the details in under " +
                    "supplier (one or the other). Line prices default to the product's cost " +
                    "price; buyer details default to our company; currency defaults to TZS.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "LPO created"),
            @ApiResponse(responseCode = "400", description = "Validation failed, product deactivated or no price"),
            @ApiResponse(responseCode = "404", description = "Store or product not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<LpoResponse>> create(@Valid @RequestBody LpoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "LPO created successfully.", HttpStatus.CREATED, lpoService.create(request)));
    }

    @PreAuthorize("hasAuthority('LPO_VIEW')")
    @GetMapping
    @Operation(summary = "List LPOs", description = "Returns active LPOs, newest first. Filter with storeId, supplierId (saved supplier) and/or status. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPOs returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<LpoResponse>>> findAll(
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) LpoStatus status,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "LPOs retrieved successfully.", HttpStatus.OK,
                lpoService.findAll(storeId, supplierId, status, page, size)));
    }

    @PreAuthorize("hasAuthority('LPO_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get an LPO by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPO returned"),
            @ApiResponse(responseCode = "404", description = "LPO not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<LpoResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "LPO retrieved successfully.", HttpStatus.OK,
                lpoService.findById(id)));
    }

    @PreAuthorize("hasAuthority('LPO_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a draft LPO", description = "Replaces the LPO's details and lines. Only DRAFT LPOs can be edited.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPO updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "LPO, store or product not found"),
            @ApiResponse(responseCode = "409", description = "LPO is not a draft"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<LpoResponse>> update(@PathVariable UUID id, @Valid @RequestBody LpoRequest request) {
        return ResponseEntity.ok(new HttpResponse<>(true, "LPO updated successfully.", HttpStatus.OK,
                lpoService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('LPO_UPDATE')")
    @PatchMapping("/{id}/approve")
    @Operation(summary = "Approve an LPO",
            description = "DRAFT → APPROVED. Records who approved it (Managing Director / CFO); defaults to the " +
                    "logged-in user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPO approved"),
            @ApiResponse(responseCode = "404", description = "LPO not found"),
            @ApiResponse(responseCode = "409", description = "LPO is not a draft"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<LpoResponse>> approve(@PathVariable UUID id,
                                                             @Valid @RequestBody(required = false) LpoApproveRequest request) {
        return ResponseEntity.ok(new HttpResponse<>(true, "LPO approved successfully.", HttpStatus.OK,
                lpoService.approve(id, request)));
    }

    @PreAuthorize("hasAuthority('LPO_UPDATE')")
    @PatchMapping("/{id}/receive")
    @Operation(summary = "Receive goods on an LPO",
            description = "Adds the received quantities to the LPO's store stock, creating stock records as needed. " +
                    "Omit items to receive everything outstanding. Status becomes PARTIALLY_RECEIVED or RECEIVED. " +
                    "Fails with 400 if a quantity exceeds what is outstanding, 409 if the LPO isn't approved.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Goods received into stock"),
            @ApiResponse(responseCode = "400", description = "Quantity exceeds what is outstanding"),
            @ApiResponse(responseCode = "404", description = "LPO not found"),
            @ApiResponse(responseCode = "409", description = "LPO not approved, already received or cancelled"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<LpoResponse>> receive(@PathVariable UUID id,
                                                             @Valid @RequestBody(required = false) LpoReceiveRequest request) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Goods received successfully.", HttpStatus.OK,
                lpoService.receive(id, request)));
    }

    @PreAuthorize("hasAuthority('LPO_UPDATE')")
    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel an LPO", description = "DRAFT or APPROVED → CANCELLED. Not possible once goods have been received.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPO cancelled"),
            @ApiResponse(responseCode = "404", description = "LPO not found"),
            @ApiResponse(responseCode = "409", description = "Goods already received, or already cancelled"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<LpoResponse>> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "LPO cancelled successfully.", HttpStatus.OK,
                lpoService.cancel(id)));
    }

    @PreAuthorize("hasAuthority('LPO_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a draft LPO", description = "Soft-deletes the LPO. Only DRAFT LPOs can be deleted.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPO deleted"),
            @ApiResponse(responseCode = "404", description = "LPO not found"),
            @ApiResponse(responseCode = "409", description = "LPO is not a draft"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        lpoService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "LPO deleted successfully.", HttpStatus.OK));
    }
}
