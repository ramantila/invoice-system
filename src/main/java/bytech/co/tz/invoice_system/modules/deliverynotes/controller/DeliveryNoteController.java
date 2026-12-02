package bytech.co.tz.invoice_system.modules.deliverynotes.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteStatus;
import bytech.co.tz.invoice_system.modules.deliverynotes.payload.DeliverRequest;
import bytech.co.tz.invoice_system.modules.deliverynotes.payload.DeliveryNoteRequest;
import bytech.co.tz.invoice_system.modules.deliverynotes.payload.ServiceDoneRequest;
import bytech.co.tz.invoice_system.modules.deliverynotes.response.ServiceRecordResponse;
import bytech.co.tz.invoice_system.modules.deliverynotes.response.DeliveryNoteResponse;
import bytech.co.tz.invoice_system.modules.deliverynotes.service.DeliveryNoteService;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/delivery-notes")
@RequiredArgsConstructor
@Tag(name = "Delivery Notes", description = "Delivers invoiced goods")
public class DeliveryNoteController {
    private final DeliveryNoteService deliveryNoteService;

    @PreAuthorize("hasAuthority('DELIVERY_NOTE_CREATE')")
    @PostMapping
    @Operation(summary = "Create a delivery note",
            description = "Creates a PENDING note from a tax invoice number (invoice_number, e.g. AVL-TI-0001-26; " +
                    "GET /api/v1/invoices/by-number returns its details first). Customer, address, phone, LPO number " +
                    "and lines are taken from the invoice. warranty_months (12, 24 or 36) sets the warranty expiry " +
                    "date from today; the first service_date is today + 3 months. The invoice must be issued or paid, and the " +
                    "quantities are reserved. Omit " +
                    "items to include everything not yet on a note. Stock is not touched until the note is delivered. " +
                    "Fails with 400 if a quantity exceeds what remains, and 409 if the invoice isn't issued/paid or " +
                    "nothing remains.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Delivery note created"),
            @ApiResponse(responseCode = "400", description = "Validation failed or quantity exceeds what remains"),
            @ApiResponse(responseCode = "404", description = "Invoice not found"),
            @ApiResponse(responseCode = "409", description = "Invoice not deliverable or fully allocated"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<DeliveryNoteResponse>> create(@Valid @RequestBody DeliveryNoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new HttpResponse<>(true,
                "Delivery note created successfully.", HttpStatus.CREATED, deliveryNoteService.create(request)));
    }

    @PreAuthorize("hasAuthority('DELIVERY_NOTE_VIEW')")
    @GetMapping
    @Operation(summary = "List delivery notes",
            description = "Returns active delivery notes, newest first. Filter with invoiceId, storeId and/or status; " +
                    "serviceDueBy=YYYY-MM-DD returns notes (not cancelled) whose next service is due by that date. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Delivery notes returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<DeliveryNoteResponse>>> findAll(
            @RequestParam(required = false) UUID invoiceId,
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) DeliveryNoteStatus status,
            @RequestParam(required = false) LocalDate serviceDueBy,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Delivery notes retrieved successfully.", HttpStatus.OK,
                deliveryNoteService.findAll(invoiceId, storeId, status, serviceDueBy, page, size)));
    }

    @PreAuthorize("hasAuthority('DELIVERY_NOTE_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a delivery note by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Delivery note returned"),
            @ApiResponse(responseCode = "404", description = "Delivery note not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<DeliveryNoteResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Delivery note retrieved successfully.", HttpStatus.OK,
                deliveryNoteService.findById(id)));
    }

    @PreAuthorize("hasAuthority('DELIVERY_NOTE_UPDATE')")
    @PatchMapping("/{id}/deliver")
    @Operation(summary = "Mark a delivery note as delivered",
            description = "PENDING → DELIVERED. For an invoice converted from a proforma, stock was already deducted at " +
                    "conversion and is not touched again. Otherwise deducts every line from the store's stock; if any product is short, " +
                    "nothing is deducted and it fails with 400. Optionally records who received the goods.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Delivered and stock deducted"),
            @ApiResponse(responseCode = "400", description = "Not enough stock"),
            @ApiResponse(responseCode = "404", description = "Delivery note not found"),
            @ApiResponse(responseCode = "409", description = "Note is not pending, or invoice no longer deliverable"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<DeliveryNoteResponse>> deliver(@PathVariable UUID id,
                                                                      @Valid @RequestBody(required = false) DeliverRequest request) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Delivery note delivered successfully.", HttpStatus.OK,
                deliveryNoteService.deliver(id, request)));
    }

    @PreAuthorize("hasAuthority('DELIVERY_NOTE_UPDATE')")
    @PostMapping("/{id}/services")
    @Operation(summary = "Record a service done",
            description = "Saves a service done on the note's goods (service_date omitted → today; serviced_by " +
                    "omitted → the logged-in user) and moves the note's next service_date to 3 months after it. " +
                    "Fails with 400 if service_date is in the future or before the last service, and 409 if the " +
                    "note is cancelled.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Service recorded; next service date updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Delivery note not found"),
            @ApiResponse(responseCode = "409", description = "Delivery note is cancelled"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<DeliveryNoteResponse>> recordService(@PathVariable UUID id,
                                                                            @Valid @RequestBody(required = false) ServiceDoneRequest request) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Service recorded successfully.", HttpStatus.OK,
                deliveryNoteService.recordService(id, request)));
    }

    @PreAuthorize("hasAuthority('DELIVERY_NOTE_VIEW')")
    @GetMapping("/{id}/services")
    @Operation(summary = "Service history of a delivery note", description = "Every service done, oldest first.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Service history returned"),
            @ApiResponse(responseCode = "404", description = "Delivery note not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<List<ServiceRecordResponse>>> findServices(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Service history retrieved successfully.", HttpStatus.OK,
                deliveryNoteService.findServices(id)));
    }

    @PreAuthorize("hasAuthority('DELIVERY_NOTE_UPDATE')")
    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending delivery note",
            description = "PENDING → CANCELLED, freeing its quantities for another note. Delivered notes can't be cancelled.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Delivery note cancelled"),
            @ApiResponse(responseCode = "404", description = "Delivery note not found"),
            @ApiResponse(responseCode = "409", description = "Note is not pending"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<DeliveryNoteResponse>> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Delivery note cancelled successfully.", HttpStatus.OK,
                deliveryNoteService.cancel(id)));
    }
}
