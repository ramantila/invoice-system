package bytech.co.tz.invoice_system.modules.proformas.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.invoices.response.InvoiceResponse;
import bytech.co.tz.invoice_system.modules.proformas.entity.ProformaStatus;
import bytech.co.tz.invoice_system.modules.proformas.payload.ProformaConvertRequest;
import bytech.co.tz.invoice_system.modules.proformas.payload.ProformaRequest;
import bytech.co.tz.invoice_system.modules.proformas.payload.ProformaStatusRequest;
import bytech.co.tz.invoice_system.modules.proformas.response.ProformaResponse;
import bytech.co.tz.invoice_system.modules.proformas.service.ProformaService;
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
@RequestMapping("/api/v1/proformas")
@RequiredArgsConstructor
@Tag(name = "Proformas", description = "Proforma invoice (quotation) management API")
public class ProformaController {
    private final ProformaService proformaService;

    @PreAuthorize("hasAuthority('PROFORMA_CREATE')")
    @PostMapping
    @Operation(summary = "Create a draft proforma",
            description = "Creates a proforma in DRAFT with the next PF number. A line's unit_price defaults to the " +
                    "product's selling price. Fails with 404 if the store or a product does not exist, and 400 if a " +
                    "product is deactivated or a discount exceeds what it applies to. Discounts can be given per line " +
                    "(items[].discount_percent or items[].discount_amount, off quantity × unit price) and/or on the " +
                    "whole proforma (discount_percent or discount_amount, off the subtotal after line discounts, " +
                    "before VAT). Send at most one of percent / amount at each level.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Proforma created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Store or product not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<ProformaResponse>> create(@Valid @RequestBody ProformaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Proforma created successfully.", HttpStatus.CREATED, proformaService.create(request)));
    }

    @PreAuthorize("hasAuthority('PROFORMA_VIEW')")
    @GetMapping
    @Operation(summary = "List proformas",
            description = "Returns active proformas, newest first. Filter with storeId, customerId (saved customer) and/or status. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proformas returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<ProformaResponse>>> findAll(
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) ProformaStatus status,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Proformas retrieved successfully.", HttpStatus.OK,
                proformaService.findAll(storeId, customerId, status, page, size)));
    }

    @PreAuthorize("hasAuthority('PROFORMA_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a proforma by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proforma returned"),
            @ApiResponse(responseCode = "404", description = "Proforma not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<ProformaResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Proforma retrieved successfully.", HttpStatus.OK, proformaService.findById(id)));
    }

    @PreAuthorize("hasAuthority('PROFORMA_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a proforma",
            description = "Replaces the store, customer, dates, lines (with their discounts), discount and tax. Fails with 409 unless the " +
                    "proforma is DRAFT or SENT.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proforma updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Proforma, store or product not found"),
            @ApiResponse(responseCode = "409", description = "Proforma can no longer be edited"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<ProformaResponse>> update(@PathVariable UUID id,
                                                                 @Valid @RequestBody ProformaRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Proforma updated successfully.", HttpStatus.OK, proformaService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('PROFORMA_UPDATE')")
    @PatchMapping("/{id}/status")
    @Operation(summary = "Change a proforma's status",
            description = "DRAFT → SENT; DRAFT/SENT → ACCEPTED or REJECTED; DRAFT/SENT/ACCEPTED → CANCELLED. " +
                    "Fails with 409 for any other change.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status changed"),
            @ApiResponse(responseCode = "400", description = "Validation failed or status not allowed here"),
            @ApiResponse(responseCode = "404", description = "Proforma not found"),
            @ApiResponse(responseCode = "409", description = "Change not allowed from the current status"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<ProformaResponse>> changeStatus(@PathVariable UUID id,
                                                                       @Valid @RequestBody ProformaStatusRequest request) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Proforma status changed successfully.", HttpStatus.OK,
                proformaService.changeStatus(id, request)));
    }

    @PreAuthorize("hasAuthority('INVOICE_CREATE')")
    @PostMapping("/{id}/convert")
    @Operation(summary = "Convert a proforma to an invoice",
            description = "Creates a DRAFT invoice with the proforma's customer, lines, discount and tax, and " +
                    "marks the proforma CONVERTED. Invoice lines are priced after their line discount (unit price = " +
                    "discounted line total ÷ quantity); the proforma's overall discount carries over, so the totals " +
                    "match. An optional body {\"lpoNumber\"} saves the customer's LPO number " +
                    "on the invoice. The lines are deducted from the proforma's store's stock now (creating or " +
                    "editing a proforma never touches stock). Fails with 400 if the store doesn't have enough stock " +
                    "for every line (the message lists each short product), and 409 unless the proforma is DRAFT, " +
                    "SENT or ACCEPTED.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Invoice created"),
            @ApiResponse(responseCode = "400", description = "Not enough stock"),
            @ApiResponse(responseCode = "404", description = "Proforma not found"),
            @ApiResponse(responseCode = "409", description = "Proforma can't be converted from its current status"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> convert(@PathVariable UUID id,
            @Valid @RequestBody(required = false) ProformaConvertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new HttpResponse<>(true,
                "Proforma converted to invoice successfully.", HttpStatus.CREATED, proformaService.convert(id, request == null ? null : request.lpoNumber())));
    }

    @PreAuthorize("hasAuthority('PROFORMA_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a proforma",
            description = "Soft-deletes the proforma (sets deleted_at). Fails with 409 if it was converted to an invoice.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proforma deleted"),
            @ApiResponse(responseCode = "404", description = "Proforma not found"),
            @ApiResponse(responseCode = "409", description = "Proforma was converted"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        proformaService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Proforma deleted successfully.", HttpStatus.OK));
    }
}
