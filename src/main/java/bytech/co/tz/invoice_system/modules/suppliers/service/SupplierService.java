package bytech.co.tz.invoice_system.modules.suppliers.service;

import bytech.co.tz.invoice_system.modules.lpos.entity.Lpo;
import bytech.co.tz.invoice_system.modules.lpos.entity.SupplierDetails;
import bytech.co.tz.invoice_system.modules.lpos.payload.SupplierDetailsRequest;
import bytech.co.tz.invoice_system.modules.suppliers.entity.Supplier;
import bytech.co.tz.invoice_system.modules.suppliers.payload.SupplierRequest;
import bytech.co.tz.invoice_system.modules.suppliers.repository.SupplierRepository;
import bytech.co.tz.invoice_system.modules.suppliers.response.SupplierResponse;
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
public class SupplierService {
    private final SupplierRepository supplierRepository;

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        String code = normaliseCode(request.code());

        if (code != null && supplierRepository.existsByCodeIgnoreCaseAndDeletedAtIsNull(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier code already exists");
        }

        Supplier supplier = Supplier.builder()
                .active(request.active() == null || request.active())
                .build();
        apply(supplier, code, request);

        return toResponse(supplierRepository.save(supplier));
    }

    // search matches name, code, contact person, phone or TIN (ignoring case); activeOnly=true is for pickers.
    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> findAll(String search, boolean activeOnly, int page, int size) {
        Specification<Supplier> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.isTrueIf(activeOnly, "active"),
                Specs.search(search, "name", "code", "contactPerson", "phone", "tin"));
        return PageResponse.of(supplierRepository.findAll(spec, Paging.of(page, size, Sort.by("name"))), this::toResponse);
    }

    @Transactional(readOnly = true)
    public SupplierResponse findById(UUID id) {
        return toResponse(getActiveSupplier(id));
    }

    @Transactional
    public SupplierResponse update(UUID id, SupplierRequest request) {
        Supplier supplier = getActiveSupplier(id);
        String code = normaliseCode(request.code());

        if (code != null && supplierRepository.existsByCodeIgnoreCaseAndDeletedAtIsNullAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier code already exists");
        }

        apply(supplier, code, request);
        if (request.active() != null) {
            supplier.setActive(request.active());
        }

        return toResponse(supplierRepository.save(supplier));
    }

    // LPOs keep their own copy of the supplier's details, so they are unaffected.
    @Transactional
    public void delete(UUID id) {
        Supplier supplier = getActiveSupplier(id);

        supplier.softDelete();
        supplierRepository.save(supplier);
    }

    // Sets an LPO's supplier from either a saved supplier (supplierId) or details
    // typed in on the LPO — exactly one of the two.
    public void applyTo(Lpo lpo, UUID supplierId, SupplierDetailsRequest details) {
        if (supplierId != null && details != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Send either supplier_id or supplier details, not both");
        }
        if (supplierId != null) {
            Supplier supplier = getActiveSupplier(supplierId);
            if (!supplier.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Supplier is deactivated: " + supplier.getName());
            }
            lpo.setLinkedSupplier(supplier);
            lpo.setSupplier(new SupplierDetails(
                    supplier.getName(), supplier.getAddress(), supplier.getPhone(), supplier.getEmail()));
        } else if (details != null) {
            lpo.setLinkedSupplier(null);
            lpo.setSupplier(new SupplierDetails(
                    details.name().trim(),
                    trimToNull(details.address()),
                    trimToNull(details.phone()),
                    trimToNull(details.email())));
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "supplier_id or supplier is required");
        }
    }

    private void apply(Supplier supplier, String code, SupplierRequest request) {
        supplier.setName(request.name().trim());
        supplier.setCode(code);
        supplier.setContactPerson(trimToNull(request.contactPerson()));
        supplier.setPhone(trimToNull(request.phone()));
        supplier.setEmail(trimToNull(request.email()));
        supplier.setAddress(trimToNull(request.address()));
        supplier.setTin(trimToNull(request.tin()));
    }

    private Supplier getActiveSupplier(UUID id) {
        return supplierRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
    }

    private static String normaliseCode(String code) {
        return code == null || code.isBlank() ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private SupplierResponse toResponse(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getCode(),
                supplier.getContactPerson(),
                supplier.getPhone(),
                supplier.getEmail(),
                supplier.getAddress(),
                supplier.getTin(),
                supplier.isActive()
        );
    }
}
