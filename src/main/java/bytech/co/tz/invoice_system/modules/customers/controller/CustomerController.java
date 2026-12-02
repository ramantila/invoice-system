package bytech.co.tz.invoice_system.modules.customers.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.customers.payload.CustomerRequest;
import bytech.co.tz.invoice_system.modules.customers.response.CustomerResponse;
import bytech.co.tz.invoice_system.modules.customers.service.CustomerService;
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
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Saved customers to pick on proformas and invoices")
public class CustomerController {
    private final CustomerService customerService;

    @PreAuthorize("hasAuthority('CUSTOMER_CREATE')")
    @PostMapping
    @Operation(summary = "Create a new customer",
            description = "Registers a customer. Fails with 409 if the code (Customer ID) is already used by another " +
                    "active customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Customer created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "409", description = "Customer code already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<CustomerResponse>> create(@Valid @RequestBody CustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "Customer created successfully.", HttpStatus.CREATED, customerService.create(request)));
    }

    @PreAuthorize("hasAuthority('CUSTOMER_VIEW')")
    @GetMapping
    @Operation(summary = "List customers",
            description = "Returns active (non-deleted) customers sorted by name. search matches name, code, phone, " +
                    "TIN or VRN; activeOnly=true also excludes deactivated customers. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customers returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<CustomerResponse>>> findAll(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Customers retrieved successfully.", HttpStatus.OK,
                customerService.findAll(search, activeOnly, page, size)));
    }

    @PreAuthorize("hasAuthority('CUSTOMER_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a customer by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer returned"),
            @ApiResponse(responseCode = "404", description = "Customer not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<CustomerResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Customer retrieved successfully.", HttpStatus.OK, customerService.findById(id)));
    }

    @PreAuthorize("hasAuthority('CUSTOMER_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a customer",
            description = "Replaces the customer's details (active is only changed when sent). Existing proformas and " +
                    "invoices keep the details they were created with. Fails with 409 if the new code is taken.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Customer not found"),
            @ApiResponse(responseCode = "409", description = "Customer code already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<CustomerResponse>> update(@PathVariable UUID id,
                                                                 @Valid @RequestBody CustomerRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Customer updated successfully.", HttpStatus.OK, customerService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('CUSTOMER_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a customer",
            description = "Soft-deletes the customer (sets deleted_at). Existing documents keep their copy of the details.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer deleted"),
            @ApiResponse(responseCode = "404", description = "Customer not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        customerService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Customer deleted successfully.", HttpStatus.OK));
    }
}
