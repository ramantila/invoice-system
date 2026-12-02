package bytech.co.tz.invoice_system.modules.customers.service;

import bytech.co.tz.invoice_system.common.document.CustomerDetails;
import bytech.co.tz.invoice_system.common.document.CustomerDetailsRequest;
import bytech.co.tz.invoice_system.common.document.SalesDocument;
import bytech.co.tz.invoice_system.modules.customers.entity.Customer;
import bytech.co.tz.invoice_system.modules.customers.payload.CustomerRequest;
import bytech.co.tz.invoice_system.modules.customers.repository.CustomerRepository;
import bytech.co.tz.invoice_system.modules.customers.response.CustomerResponse;
import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import org.springframework.data.domain.Sort;
import bytech.co.tz.invoice_system.common.pagination.Specs;
import org.springframework.data.jpa.domain.Specification;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customerRepository;

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        String code = normaliseCode(request.code());

        if (customerRepository.existsByCodeIgnoreCaseAndDeletedAtIsNull(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer code already exists");
        }

        Customer customer = Customer.builder()
                .active(request.active() == null || request.active())
                .build();
        apply(customer, code, request);

        return toResponse(customerRepository.save(customer));
    }

    // search matches name, code, phone, TIN or VRN (ignoring case); activeOnly=true is for pickers.
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> findAll(String search, boolean activeOnly, int page, int size) {
        Specification<Customer> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.isTrueIf(activeOnly, "active"),
                Specs.search(search, "name", "code", "phone", "tin", "vrn"));
        return PageResponse.of(customerRepository.findAll(spec, Paging.of(page, size, Sort.by("name"))), this::toResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponse findById(UUID id) {
        return toResponse(getActiveCustomer(id));
    }

    @Transactional
    public CustomerResponse update(UUID id, CustomerRequest request) {
        Customer customer = getActiveCustomer(id);
        String code = normaliseCode(request.code());

        if (customerRepository.existsByCodeIgnoreCaseAndDeletedAtIsNullAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer code already exists");
        }

        apply(customer, code, request);
        if (request.active() != null) {
            customer.setActive(request.active());
        }

        return toResponse(customerRepository.save(customer));
    }

    // Documents keep their own copy of the customer's details, so they are unaffected.
    @Transactional
    public void delete(UUID id) {
        Customer customer = getActiveCustomer(id);

        customer.softDelete();
        customerRepository.save(customer);
    }

    // Sets a proforma's or invoice's customer from either a saved customer (customerId)
    // or details typed in on the document — exactly one of the two.
    public void applyTo(SalesDocument document, UUID customerId, CustomerDetailsRequest details) {
        if (customerId != null && details != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Send either customer_id or customer details, not both");
        }
        if (customerId != null) {
            Customer customer = getActiveCustomer(customerId);
            if (!customer.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Customer is deactivated: " + customer.getName());
            }
            document.setLinkedCustomer(customer);
            document.setCustomer(CustomerDetails.from(customer));
        } else if (details != null) {
            document.setLinkedCustomer(null);
            document.setCustomer(CustomerDetails.from(details));
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "customer_id or customer is required");
        }
    }

    private void apply(Customer customer, String code, CustomerRequest request) {
        customer.setName(request.name().trim());
        customer.setCode(code);
        customer.setPhone(trimToNull(request.phone()));
        customer.setEmail(trimToNull(request.email()));
        customer.setPoBox(trimToNull(request.poBox()));
        customer.setAddress(trimToNull(request.address()));
        customer.setCity(trimToNull(request.city()));
        customer.setTin(trimToNull(request.tin()));
        customer.setVrn(trimToNull(request.vrn()));
    }

    private Customer getActiveCustomer(UUID id) {
        return customerRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    }

    private static String normaliseCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getCode(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getPoBox(),
                customer.getAddress(),
                customer.getCity(),
                customer.getTin(),
                customer.getVrn(),
                customer.isActive()
        );
    }
}
