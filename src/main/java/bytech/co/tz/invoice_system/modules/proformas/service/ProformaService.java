package bytech.co.tz.invoice_system.modules.proformas.service;

import bytech.co.tz.invoice_system.common.document.*;
import bytech.co.tz.invoice_system.modules.invoices.entity.Invoice;
import bytech.co.tz.invoice_system.modules.invoices.repository.InvoiceRepository;
import bytech.co.tz.invoice_system.modules.invoices.response.InvoiceResponse;
import bytech.co.tz.invoice_system.modules.invoices.service.InvoiceService;
import bytech.co.tz.invoice_system.modules.proformas.entity.Proforma;
import bytech.co.tz.invoice_system.modules.proformas.entity.ProformaItem;
import bytech.co.tz.invoice_system.modules.proformas.entity.ProformaStatus;
import bytech.co.tz.invoice_system.modules.proformas.payload.ProformaItemRequest;
import bytech.co.tz.invoice_system.modules.proformas.payload.ProformaRequest;
import bytech.co.tz.invoice_system.modules.proformas.payload.ProformaStatusRequest;
import bytech.co.tz.invoice_system.modules.proformas.repository.ProformaRepository;
import bytech.co.tz.invoice_system.modules.proformas.response.ProformaItemResponse;
import bytech.co.tz.invoice_system.modules.proformas.response.ProformaResponse;
import bytech.co.tz.invoice_system.modules.store.entity.Store;
import bytech.co.tz.invoice_system.modules.store.repository.StoreRepository;
import bytech.co.tz.invoice_system.modules.customers.service.CustomerService;
import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import org.springframework.data.domain.Sort;
import bytech.co.tz.invoice_system.common.pagination.Specs;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProformaService {
    // Sequence key; the printed number is AVL-PI-0001-26 (counter, then two-digit year).
    private static final String NUMBER_PREFIX = "PF";

    private static final Set<ProformaStatus> OPEN = EnumSet.of(
            ProformaStatus.DRAFT, ProformaStatus.SENT, ProformaStatus.ACCEPTED);

    // Target status → statuses it can be reached from via PATCH /status.
    private static final Map<ProformaStatus, Set<ProformaStatus>> TRANSITIONS = Map.of(
            ProformaStatus.SENT, EnumSet.of(ProformaStatus.DRAFT),
            ProformaStatus.ACCEPTED, EnumSet.of(ProformaStatus.DRAFT, ProformaStatus.SENT),
            ProformaStatus.REJECTED, EnumSet.of(ProformaStatus.DRAFT, ProformaStatus.SENT),
            ProformaStatus.CANCELLED, OPEN
    );

    private final ProformaRepository proformaRepository;
    private final StoreRepository storeRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;
    private final DocumentLineResolver documentLineResolver;
    private final CustomerService customerService;
    private final DocumentNumberService documentNumberService;

    @Value("${app.proforma.number-prefix}")
    private String numberPrefix;

    @Transactional
    public ProformaResponse create(ProformaRequest request) {
        Proforma proforma = Proforma.builder()
                .number(nextNumber())
                .status(ProformaStatus.DRAFT)
                .build();
        apply(proforma, request);

        return toResponse(proformaRepository.save(proforma));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProformaResponse> findAll(UUID storeId, UUID customerId, ProformaStatus status, int page, int size) {
        Specification<Proforma> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.equal(storeId, "store", "id"),
                Specs.equal(customerId, "linkedCustomer", "id"),
                Specs.equal(status, "status"));
        Page<Proforma> proformas = proformaRepository.findAll(spec, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        Map<UUID, Invoice> invoices = invoicesByProforma(proformas.stream().map(Proforma::getId).toList());

        return PageResponse.of(proformas, proforma -> toResponse(proforma, invoices.get(proforma.getId())));
    }

    @Transactional(readOnly = true)
    public ProformaResponse findById(UUID id) {
        return toResponse(getActiveProforma(id));
    }

    // Draft and sent proformas can still be revised.
    @Transactional
    public ProformaResponse update(UUID id, ProformaRequest request) {
        Proforma proforma = getActiveProforma(id);
        if (proforma.getStatus() != ProformaStatus.DRAFT && proforma.getStatus() != ProformaStatus.SENT) {
            throw conflict(proforma, "edited");
        }

        apply(proforma, request);

        return toResponse(proformaRepository.save(proforma));
    }

    @Transactional
    public ProformaResponse changeStatus(UUID id, ProformaStatusRequest request) {
        Proforma proforma = getLockedProforma(id);
        Set<ProformaStatus> allowedFrom = TRANSITIONS.get(request.status());
        if (allowedFrom == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "status must be one of SENT, ACCEPTED, REJECTED or CANCELLED");
        }
        if (!allowedFrom.contains(proforma.getStatus())) {
            throw conflict(proforma, "changed to " + request.status().name().toLowerCase());
        }

        proforma.setStatus(request.status());

        return toResponse(proformaRepository.save(proforma));
    }

    // Creates a draft invoice from the proforma, deducting its lines from the store's
    // stock, and marks the proforma CONVERTED. Creating or editing a proforma never touches stock.
    @Transactional
    public InvoiceResponse convert(UUID id, String lpoNumber) {
        return convert(getLockedProforma(id), lpoNumber);
    }

    // Same as convert, looking the proforma up by its number (e.g. AVL-PI-0001-26).
    @Transactional
    public InvoiceResponse convertByNumber(String proformaNumber, String lpoNumber) {
        Proforma proforma = proformaRepository.findWithLockByNumberIgnoreCaseAndDeletedAtIsNull(proformaNumber.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Proforma " + proformaNumber.trim() + " not found"));
        return convert(proforma, lpoNumber);
    }

    private InvoiceResponse convert(Proforma proforma, String lpoNumber) {
        if (!OPEN.contains(proforma.getStatus())) {
            throw conflict(proforma, "converted to an invoice");
        }
        InvoiceResponse invoice = invoiceService.createFromProforma(proforma, lpoNumber);
        proforma.setStatus(ProformaStatus.CONVERTED);
        proformaRepository.save(proforma);

        return invoice;
    }

    @Transactional
    public void delete(UUID id) {
        Proforma proforma = getActiveProforma(id);
        if (proforma.getStatus() == ProformaStatus.CONVERTED) {
            throw conflict(proforma, "deleted");
        }

        proforma.softDelete();
        proformaRepository.save(proforma);
    }

    private void apply(Proforma proforma, ProformaRequest request) {
        LocalDate issueDate = request.issueDate() != null ? request.issueDate() : LocalDate.now();
        if (request.validUntil() != null && request.validUntil().isBefore(issueDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "valid_until cannot be before issue_date");
        }

        List<DocumentLineResolver.ResolvedLine> lines = documentLineResolver.resolve(
                request.items().stream().map(ProformaItemRequest::toLineItemRequest).toList());

        proforma.setStore(getActiveStore(request.storeId()));
        customerService.applyTo(proforma, request.customerId(), request.customer());
        proforma.setIssueDate(issueDate);
        proforma.setValidUntil(request.validUntil());
        proforma.setNotes(trimToNull(request.notes()));

        proforma.getItems().clear();
        for (int i = 0; i < lines.size(); i++) {
            DocumentLineResolver.ResolvedLine line = lines.get(i);
            ProformaItemRequest itemRequest = request.items().get(i);
            ProformaItem item = ProformaItem.builder().proforma(proforma).build();
            item.copyFrom(line);
            applyLineDiscount(item, line, itemRequest);
            proforma.getItems().add(item);
        }
        // Subtotal is the sum of the lines after their own discounts; the document discount comes off that.
        proforma.applyAmounts(DocumentAmounts.calculate(
                proforma.getItems().stream().map(ProformaItem::getLineTotal).toList(),
                request.discountAmount(), request.discountPercent(), request.taxRate()));
        proforma.setDiscountPercent(scaleOrNull(request.discountPercent()));
    }

    // Line total = quantity × unit price − line discount (a percentage of that, or a fixed amount).
    private void applyLineDiscount(ProformaItem item, DocumentLineResolver.ResolvedLine line,
                                   ProformaItemRequest request) {
        if (request.discountPercent() != null && request.discountAmount() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line " + line.lineNumber()
                    + ": send either discount_percent or discount_amount, not both");
        }
        BigDecimal gross = line.lineTotal();
        BigDecimal discount = request.discountPercent() != null
                ? gross.multiply(request.discountPercent()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : request.discountAmount() != null
                        ? request.discountAmount().setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(2);
        if (discount.compareTo(gross) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line " + line.lineNumber()
                    + ": discount_amount cannot exceed the line amount (" + gross.toPlainString() + ")");
        }
        item.setDiscountPercent(scaleOrNull(request.discountPercent()));
        item.setDiscountAmount(discount);
        item.setLineTotal(gross.subtract(discount));
    }

    private static BigDecimal scaleOrNull(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private String nextNumber() {
        return String.format("%s-%04d-%02d", numberPrefix, documentNumberService.nextValue(NUMBER_PREFIX),
                LocalDate.now().getYear() % 100);
    }

    private Map<UUID, Invoice> invoicesByProforma(Collection<UUID> proformaIds) {
        if (proformaIds.isEmpty()) {
            return Map.of();
        }
        return invoiceRepository.findAllByProforma_IdInAndDeletedAtIsNull(proformaIds)
                .stream()
                .collect(Collectors.toMap(invoice -> invoice.getProforma().getId(), Function.identity(), (a, b) -> a));
    }

    private ResponseStatusException conflict(Proforma proforma, String action) {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "This proforma is " + proforma.getStatus().name().toLowerCase() + ", so it can't be " + action);
    }

    private Proforma getActiveProforma(UUID id) {
        return proformaRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proforma not found"));
    }

    private Proforma getLockedProforma(UUID id) {
        return proformaRepository.findWithLockByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proforma not found"));
    }

    private Store getActiveStore(UUID storeId) {
        return storeRepository.findByIdAndDeletedAtIsNull(storeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ProformaResponse toResponse(Proforma proforma) {
        return toResponse(proforma, invoicesByProforma(List.of(proforma.getId())).get(proforma.getId()));
    }

    private ProformaResponse toResponse(Proforma proforma, Invoice invoice) {
        boolean expired = OPEN.contains(proforma.getStatus())
                && proforma.getValidUntil() != null
                && proforma.getValidUntil().isBefore(LocalDate.now());

        return new ProformaResponse(
                proforma.getId(),
                proforma.getNumber(),
                proforma.getStatus(),
                proforma.getStore().getId(),
                proforma.getStore().getName(),
                proforma.getLinkedCustomer() == null ? null : proforma.getLinkedCustomer().getId(),
                CustomerDetailsResponse.from(proforma.getCustomer()),
                proforma.getIssueDate(),
                proforma.getValidUntil(),
                expired,
                proforma.getNotes(),
                proforma.getItems().stream()
                        .map(item -> new ProformaItemResponse(
                                item.getId(),
                                item.getLineNumber(),
                                item.getProduct().getId(),
                                item.getProductCode(),
                                item.getDescription(),
                                item.getUnit(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getLineTotal().add(item.getDiscountAmount()),
                                item.getDiscountPercent(),
                                item.getDiscountAmount(),
                                item.getLineTotal(),
                                item.getSerialNumbers()))
                        .toList(),
                proforma.getSubtotal(),
                proforma.getDiscountPercent(),
                proforma.getDiscountAmount(),
                proforma.getSubtotal().subtract(proforma.getDiscountAmount()),
                proforma.getTaxRate(),
                proforma.getTaxAmount(),
                proforma.getTotalAmount(),
                invoice == null ? null : invoice.getId(),
                invoice == null ? null : invoice.getNumber()
        );
    }
}
