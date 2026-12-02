package bytech.co.tz.invoice_system.modules.invoices.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceStatus;
import bytech.co.tz.invoice_system.modules.invoices.payload.InvoiceFromProformaRequest;
import bytech.co.tz.invoice_system.modules.invoices.payload.InvoiceRequest;
import bytech.co.tz.invoice_system.modules.invoices.response.InvoiceResponse;
import bytech.co.tz.invoice_system.modules.invoices.service.InvoiceService;
import bytech.co.tz.invoice_system.modules.proformas.service.ProformaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import bytech.co.tz.invoice_system.modules.invoices.response.LpoFileDownload;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices", description = "Invoice management API")
public class InvoiceController {
    private final InvoiceService invoiceService;
    private final ProformaService proformaService;

    @PreAuthorize("hasAuthority('INVOICE_CREATE')")
    @PostMapping
    @Operation(summary = "Create a draft invoice",
            description = "Creates an invoice in DRAFT with the next INV number. A line's unit_price defaults to the " +
                    "product's selling price. Fails with 404 if the store or a product does not exist, and 400 if a " +
                    "product is deactivated, the discount exceeds the subtotal, or both discount_amount and " +
                    "discount_percent are sent. Give the discount as a fixed discount_amount or as discount_percent " +
                    "of the subtotal; either way it is taken off before VAT.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Invoice created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Store or product not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> create(@Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Invoice created successfully.", HttpStatus.CREATED, invoiceService.create(request)));
    }

    @PreAuthorize("hasAuthority('INVOICE_CREATE')")
    @PostMapping("/from-proforma")
    @Operation(summary = "Create a tax invoice from a proforma number and the customer's LPO number",
            description = "Finds the proforma by its number (e.g. AVL-PI-0001-26, any letter case) and creates a DRAFT " +
                    "invoice with its customer, lines, prices, discount and tax, saving the LPO number on the invoice. " +
                    "The lines are deducted from the proforma's store's stock and the proforma is marked CONVERTED. " +
                    "Fails with 400 if the proforma's store doesn't have enough " +
                    "stock for every line (the message lists each short product), 404 if no proforma has that number, " +
                    "and 409 unless the proforma is DRAFT, SENT or ACCEPTED.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Invoice created"),
            @ApiResponse(responseCode = "400", description = "Validation failed or not enough stock"),
            @ApiResponse(responseCode = "404", description = "Proforma not found"),
            @ApiResponse(responseCode = "409", description = "Proforma can't be converted from its current status"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> createFromProforma(
            @Valid @RequestBody InvoiceFromProformaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new HttpResponse<>(true,
                "Invoice created from proforma successfully.", HttpStatus.CREATED,
                proformaService.convertByNumber(request.proformaNumber(), request.lpoNumber())));
    }

    @PreAuthorize("hasAuthority('INVOICE_VIEW')")
    @GetMapping
    @Operation(summary = "List invoices",
            description = "Returns active invoices, newest first. Filter with storeId, customerId (saved customer) and/or status. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoices returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<InvoiceResponse>>> findAll(
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Invoices retrieved successfully.", HttpStatus.OK,
                invoiceService.findAll(storeId, customerId, status, page, size)));
    }

    @PreAuthorize("hasAuthority('INVOICE_VIEW')")
    @GetMapping("/by-number")
    @Operation(summary = "Get an invoice by its tax invoice number",
            description = "Finds the invoice by its number (e.g. AVL-TI-0001-26, any letter case) and returns all its " +
                    "details: customer, LPO number, lines with delivered and remaining quantities, and totals. Use it " +
                    "to fill in a new delivery note. Fails with 404 if no invoice has that number.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice returned"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> findByNumber(@RequestParam String number) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Invoice retrieved successfully.", HttpStatus.OK,
                invoiceService.findByNumber(number)));
    }

    @PreAuthorize("hasAuthority('INVOICE_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get an invoice by id",
            description = "Each line includes how much is delivered and how much is still to be put on a delivery note.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice returned"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Invoice retrieved successfully.", HttpStatus.OK, invoiceService.findById(id)));
    }

    @PreAuthorize("hasAuthority('INVOICE_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a draft invoice",
            description = "Replaces the store, customer, dates, lines, discount (discount_amount or discount_percent) " +
                    "and tax. For an invoice converted from a proforma, the stock follows the edit (old lines go " +
                    "back, new lines come out; 400 if short). Fails with 409 unless the invoice is DRAFT.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Invoice, store or product not found"),
            @ApiResponse(responseCode = "409", description = "Invoice is not a draft"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> update(@PathVariable UUID id,
                                                                @Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Invoice updated successfully.", HttpStatus.OK, invoiceService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('INVOICE_UPDATE')")
    @PostMapping(value = "/{id}/lpo-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload the customer's LPO as a PDF",
            description = "multipart/form-data with the PDF in the \"file\" field (max 10 MB). Replaces any LPO " +
                    "file already on the invoice. Allowed in any status except CANCELLED. Fails with 400 if the file " +
                    "is missing or not a PDF, 413 if it is too large, and 409 if the invoice is cancelled.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPO file uploaded"),
            @ApiResponse(responseCode = "400", description = "File missing or not a PDF"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "409", description = "Invoice is cancelled"),
            @ApiResponse(responseCode = "413", description = "File too large"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> uploadLpoFile(@PathVariable UUID id,
                                                                       @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(new HttpResponse<>(true, "LPO file uploaded successfully.", HttpStatus.OK,
                invoiceService.uploadLpoFile(id, file)));
    }

    @PreAuthorize("hasAuthority('INVOICE_VIEW')")
    @GetMapping("/{id}/lpo-file")
    @Operation(summary = "Download the invoice's LPO PDF",
            description = "Returns the PDF itself (application/pdf). Add ?download=true to save it instead of " +
                    "opening it in the browser. 404 if no LPO file was uploaded.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PDF returned"),
            @ApiResponse(responseCode = "404", description = "Invoice or LPO file not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<byte[]> downloadLpoFile(@PathVariable UUID id,
                                                  @RequestParam(defaultValue = "false") boolean download) {
        LpoFileDownload file = invoiceService.getLpoFile(id);
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(file.fileName())
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.data());
    }

    @PreAuthorize("hasAuthority('INVOICE_UPDATE')")
    @DeleteMapping("/{id}/lpo-file")
    @Operation(summary = "Remove the invoice's LPO PDF")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "LPO file removed"),
            @ApiResponse(responseCode = "404", description = "Invoice or LPO file not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> deleteLpoFile(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "LPO file removed successfully.", HttpStatus.OK,
                invoiceService.deleteLpoFile(id)));
    }

    @PreAuthorize("hasAuthority('INVOICE_UPDATE')")
    @PatchMapping("/{id}/issue")
    @Operation(summary = "Issue an invoice",
            description = "DRAFT → ISSUED. The invoice can no longer be edited, and delivery notes can be created for it.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice issued"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "409", description = "Invoice is not a draft"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> issue(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Invoice issued successfully.", HttpStatus.OK, invoiceService.issue(id)));
    }

    @PreAuthorize("hasAuthority('INVOICE_UPDATE')")
    @PatchMapping("/{id}/mark-paid")
    @Operation(summary = "Mark an invoice as paid", description = "ISSUED → PAID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice marked as paid"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "409", description = "Invoice is not issued"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> markPaid(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Invoice marked as paid.", HttpStatus.OK, invoiceService.markPaid(id)));
    }

    @PreAuthorize("hasAuthority('INVOICE_UPDATE')")
    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel an invoice",
            description = "DRAFT or ISSUED → CANCELLED; its pending delivery notes are cancelled too, and stock taken " +
                    "when it was converted from a proforma goes back. Fails with 409 " +
                    "if it is paid or any goods were already delivered.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice cancelled"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "409", description = "Invoice is paid, cancelled, or has delivered goods"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<InvoiceResponse>> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Invoice cancelled successfully.", HttpStatus.OK, invoiceService.cancel(id)));
    }

    @PreAuthorize("hasAuthority('INVOICE_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a draft invoice",
            description = "Soft-deletes the invoice (sets deleted_at), returning any stock taken when it was converted " +
                    "from a proforma. Only drafts can be deleted; cancel an issued one instead.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice deleted"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "409", description = "Invoice is not a draft"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        invoiceService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Invoice deleted successfully.", HttpStatus.OK));
    }
}
