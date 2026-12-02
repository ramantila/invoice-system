package bytech.co.tz.invoice_system.modules.deliverynotes.service;

import bytech.co.tz.invoice_system.common.document.CustomerDetailsResponse;
import bytech.co.tz.invoice_system.common.document.DocumentNumberService;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNote;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteItem;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteStatus;
import bytech.co.tz.invoice_system.modules.deliverynotes.payload.DeliverRequest;
import bytech.co.tz.invoice_system.modules.deliverynotes.payload.DeliveryNoteItemRequest;
import bytech.co.tz.invoice_system.modules.deliverynotes.payload.DeliveryNoteRequest;
import bytech.co.tz.invoice_system.modules.deliverynotes.payload.ServiceDoneRequest;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.ServiceRecord;
import bytech.co.tz.invoice_system.modules.deliverynotes.repository.ServiceRecordRepository;
import bytech.co.tz.invoice_system.modules.deliverynotes.response.ServiceRecordResponse;
import bytech.co.tz.invoice_system.modules.deliverynotes.repository.DeliveryNoteItemRepository;
import bytech.co.tz.invoice_system.modules.deliverynotes.repository.DeliveryNoteItemRepository.ItemProgress;
import bytech.co.tz.invoice_system.modules.deliverynotes.repository.DeliveryNoteRepository;
import bytech.co.tz.invoice_system.modules.deliverynotes.response.DeliveryNoteItemResponse;
import bytech.co.tz.invoice_system.modules.deliverynotes.response.DeliveryNoteResponse;
import bytech.co.tz.invoice_system.modules.invoices.entity.Invoice;
import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceItem;
import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceStatus;
import bytech.co.tz.invoice_system.modules.invoices.repository.InvoiceRepository;
import bytech.co.tz.invoice_system.modules.stocks.service.StockService;
import bytech.co.tz.invoice_system.modules.users.service.CurrentUserService;
import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import org.springframework.data.domain.Sort;
import bytech.co.tz.invoice_system.common.pagination.Specs;
import org.springframework.data.jpa.domain.Specification;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DeliveryNoteService {
    // Sequence key; the printed number is AV/2026/<customer>/<store>/0001.
    private static final String NUMBER_PREFIX = "DN";

    private static final Set<Integer> WARRANTY_MONTHS = Set.of(12, 24, 36);
    private static final int SERVICE_INTERVAL_MONTHS = 3;

    private final DeliveryNoteRepository deliveryNoteRepository;
    private final DeliveryNoteItemRepository deliveryNoteItemRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final InvoiceRepository invoiceRepository;
    private final StockService stockService;
    private final DocumentNumberService documentNumberService;
    private final CurrentUserService currentUserService;

    @Value("${app.delivery-note.number-prefix}")
    private String numberPrefix;

    // Reserves invoice quantities on a PENDING note; stock only moves on deliver().
    @Transactional
    public DeliveryNoteResponse create(DeliveryNoteRequest request) {
        if (!WARRANTY_MONTHS.contains(request.warrantyMonths())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "warranty_months must be 12, 24 or 36");
        }
        Invoice invoice = getLockedInvoice(request);
        requireDeliverable(invoice);
        LocalDate generatedOn = LocalDate.now();

        Map<UUID, ItemProgress> progress = deliveryNoteItemRepository.progressByInvoiceItem(List.of(invoice.getId()));
        Map<UUID, BigDecimal> remaining = new LinkedHashMap<>();
        for (InvoiceItem item : invoice.getItems()) {
            remaining.put(item.getId(), item.getQuantity().subtract(
                    progress.getOrDefault(item.getId(), ItemProgress.NONE).allocated()));
        }

        String preparedBy = trimToNull(request.preparedBy());
        String attentionPhone = trimToNull(request.attentionPhone());
        String customerOrderNumber = trimToNull(request.customerOrderNumber());

        DeliveryNote note = DeliveryNote.builder()
                .number(nextNumber(invoice))
                .invoice(invoice)
                .store(invoice.getStore())
                .status(DeliveryNoteStatus.PENDING)
                .deliveryAddress(request.deliveryAddress() == null || request.deliveryAddress().isBlank()
                        ? invoice.getCustomer().fullAddress()
                        : request.deliveryAddress().trim())
                .notes(trimToNull(request.notes()))
                .customerOrderNumber(customerOrderNumber == null ? invoice.getLpoNumber() : customerOrderNumber)
                .deliveryDate(request.deliveryDate() == null ? LocalDate.now() : request.deliveryDate())
                .attention(trimToNull(request.attention()))
                .attentionPhone(attentionPhone == null ? invoice.getCustomer().getPhone() : attentionPhone)
                .contactPerson(trimToNull(request.contactPerson()))
                .contactPhone(trimToNull(request.contactPhone()))
                .preparedBy(preparedBy == null ? currentUserService.fullName() : preparedBy)
                .authorisedBy(trimToNull(request.authorisedBy()))
                .warrantyMonths(request.warrantyMonths())
                .warrantyExpiryDate(generatedOn.plusMonths(request.warrantyMonths()))
                .serviceDate(generatedOn.plusMonths(SERVICE_INTERVAL_MONTHS))
                .build();

        if (request.items() == null || request.items().isEmpty()) {
            for (InvoiceItem item : invoice.getItems()) {
                BigDecimal quantity = remaining.get(item.getId());
                if (quantity.signum() > 0) {
                    addItem(note, item, quantity, defaultRemarks(item, quantity));
                }
            }
            if (note.getItems().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Everything on this invoice is already on delivery notes");
            }
        } else {
            Map<UUID, InvoiceItem> invoiceItems = new HashMap<>();
            invoice.getItems().forEach(item -> invoiceItems.put(item.getId(), item));
            Set<UUID> seen = new HashSet<>();

            for (DeliveryNoteItemRequest line : request.items()) {
                InvoiceItem item = invoiceItems.get(line.invoiceItemId());
                if (item == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Invoice item " + line.invoiceItemId() + " is not on this invoice");
                }
                if (!seen.add(item.getId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Invoice item " + line.invoiceItemId() + " is listed more than once");
                }
                BigDecimal left = remaining.get(item.getId());
                if (line.quantity().compareTo(left) > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Only " + left.toPlainString() + " " + item.getUnit() + " of " + item.getDescription()
                                    + " remain to be delivered");
                }
                String remarks = trimToNull(line.remarks());
                addItem(note, item, line.quantity(), remarks != null ? remarks : defaultRemarks(item, line.quantity()));
            }
        }

        return toResponse(deliveryNoteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public PageResponse<DeliveryNoteResponse> findAll(UUID invoiceId, UUID storeId, DeliveryNoteStatus status,
                                                      LocalDate serviceDueBy, int page, int size) {
        Specification<DeliveryNote> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.equal(invoiceId, "invoice", "id"),
                Specs.equal(storeId, "store", "id"),
                Specs.equal(status, "status"),
                serviceDueBy(serviceDueBy));
        return PageResponse.of(deliveryNoteRepository.findAll(spec, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public DeliveryNoteResponse findById(UUID id) {
        return toResponse(deliveryNoteRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery note not found")));
    }

    // PENDING → DELIVERED: deducts every line from the store's stock, all or nothing —
    // unless the invoice already took its stock when it was converted from a proforma.
    @Transactional
    public DeliveryNoteResponse deliver(UUID id, DeliverRequest request) {
        DeliveryNote note = getLockedNote(id);
        requirePending(note, "delivered");
        requireDeliverable(note.getInvoice());

        UUID storeId = note.getStore().getId();
        if (!note.getInvoice().isStockDeducted()) {
            note.getItems().stream()
                    .sorted(Comparator.comparing((DeliveryNoteItem item) -> item.getInvoiceItem().getProduct().getId()))
                    .forEach(item -> stockService.deduct(
                            storeId,
                            item.getInvoiceItem().getProduct().getId(),
                            item.getInvoiceItem().getDescription(),
                            item.getQuantity()));
        }

        note.setStatus(DeliveryNoteStatus.DELIVERED);
        note.setDeliveredAt(Instant.now());
        if (request != null && request.receivedBy() != null && !request.receivedBy().isBlank()) {
            note.setReceivedBy(request.receivedBy().trim());
        }

        return toResponse(deliveryNoteRepository.save(note));
    }

    // Records a service done on the note's goods and moves the next service date
    // to 3 months after the day it was done.
    @Transactional
    public DeliveryNoteResponse recordService(UUID id, ServiceDoneRequest request) {
        DeliveryNote note = getLockedNote(id);
        if (note.getStatus() == DeliveryNoteStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This delivery note is cancelled, so a service can't be recorded");
        }

        LocalDate doneOn = request == null || request.serviceDate() == null ? LocalDate.now() : request.serviceDate();
        if (note.getLastServiceDate() != null && doneOn.isBefore(note.getLastServiceDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "service_date cannot be before the last service (" + note.getLastServiceDate() + ")");
        }
        String servicedBy = request == null ? null : trimToNull(request.servicedBy());
        LocalDate next = doneOn.plusMonths(SERVICE_INTERVAL_MONTHS);

        serviceRecordRepository.save(ServiceRecord.builder()
                .deliveryNote(note)
                .serviceDate(doneOn)
                .dueDate(note.getServiceDate())
                .nextServiceDate(next)
                .servicedBy(servicedBy == null ? currentUserService.fullName() : servicedBy)
                .notes(request == null ? null : trimToNull(request.notes()))
                .build());

        note.setLastServiceDate(doneOn);
        note.setServiceDate(next);

        return toResponse(deliveryNoteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public List<ServiceRecordResponse> findServices(UUID id) {
        DeliveryNote note = deliveryNoteRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery note not found"));
        return serviceRecordRepository
                .findAllByDeliveryNote_IdAndDeletedAtIsNullOrderByServiceDateAscCreatedAtAsc(note.getId())
                .stream()
                .map(record -> new ServiceRecordResponse(
                        record.getId(),
                        record.getServiceDate(),
                        record.getDueDate(),
                        record.getNextServiceDate(),
                        record.getServicedBy(),
                        record.getNotes()))
                .toList();
    }

    // Notes (not cancelled) whose next service is due on or before the date.
    private static Specification<DeliveryNote> serviceDueBy(LocalDate date) {
        return (root, query, cb) -> date == null ? cb.conjunction() : cb.and(
                cb.lessThanOrEqualTo(root.get("serviceDate"), date),
                cb.notEqual(root.get("status"), DeliveryNoteStatus.CANCELLED));
    }

    // PENDING → CANCELLED: frees the reserved quantities for another note.
    @Transactional
    public DeliveryNoteResponse cancel(UUID id) {
        DeliveryNote note = getLockedNote(id);
        requirePending(note, "cancelled");

        note.setStatus(DeliveryNoteStatus.CANCELLED);

        return toResponse(deliveryNoteRepository.save(note));
    }

    // Locked so two notes created at once can't both take the same remaining quantity.
    private Invoice getLockedInvoice(DeliveryNoteRequest request) {
        String number = trimToNull(request.invoiceNumber());
        if (number != null && request.invoiceId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Send either invoice_number or invoice_id, not both");
        }
        if (number != null) {
            return invoiceRepository.findWithLockByNumberIgnoreCaseAndDeletedAtIsNull(number)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No invoice with number " + number));
        }
        if (request.invoiceId() != null) {
            return invoiceRepository.findWithLockByIdAndDeletedAtIsNull(request.invoiceId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invoice_number is required");
    }

    private void addItem(DeliveryNote note, InvoiceItem invoiceItem, BigDecimal quantity, String remarks) {
        note.getItems().add(DeliveryNoteItem.builder()
                .deliveryNote(note)
                .invoiceItem(invoiceItem)
                .lineNumber(note.getItems().size() + 1)
                .quantity(quantity)
                .remarks(remarks)
                .build());
    }

    // The invoice line's serial numbers, but only when this note carries the whole line;
    // on a part delivery we can't tell which serials are going.
    private static String defaultRemarks(InvoiceItem item, BigDecimal quantity) {
        return item.getSerialNumbers() != null && quantity.compareTo(item.getQuantity()) == 0
                ? "S/N: " + item.getSerialNumbers()
                : null;
    }

    // e.g. AV/2026/TANESCO/MAIN/0001; the counter runs across all customers and stores, restarting yearly.
    private String nextNumber(Invoice invoice) {
        long value = documentNumberService.nextValue(NUMBER_PREFIX);
        String customerCode = invoice.getCustomer().getCode() != null
                ? invoice.getCustomer().getCode()
                : codeFrom(invoice.getCustomer().getName());
        String storeCode = invoice.getStore().getCode() != null
                ? invoice.getStore().getCode()
                : codeFrom(invoice.getStore().getName());
        return String.join("/", numberPrefix, String.valueOf(LocalDate.now().getYear()),
                customerCode, storeCode, String.format("%04d", value));
    }

    // First word of a name as a code, e.g. "Tanesco Ltd" → TANESCO; used when no code was given.
    private static String codeFrom(String name) {
        String firstWord = name.trim().split("\\s+")[0].replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (firstWord.isEmpty()) {
            return "NA";
        }
        return firstWord.length() > 10 ? firstWord.substring(0, 10) : firstWord;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void requireDeliverable(Invoice invoice) {
        if (invoice.getStatus() != InvoiceStatus.ISSUED && invoice.getStatus() != InvoiceStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Invoice " + invoice.getNumber() + " is " + invoice.getStatus().name().toLowerCase()
                            + "; only issued or paid invoices can be delivered");
        }
    }

    private void requirePending(DeliveryNote note, String action) {
        if (note.getStatus() != DeliveryNoteStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This delivery note is " + note.getStatus().name().toLowerCase() + ", so it can't be " + action);
        }
    }

    private DeliveryNote getLockedNote(UUID id) {
        return deliveryNoteRepository.findWithLockByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery note not found"));
    }

    private DeliveryNoteResponse toResponse(DeliveryNote note) {
        Invoice invoice = note.getInvoice();
        return new DeliveryNoteResponse(
                note.getId(),
                note.getNumber(),
                note.getStatus(),
                invoice.getId(),
                invoice.getNumber(),
                note.getStore().getId(),
                note.getStore().getName(),
                CustomerDetailsResponse.from(invoice.getCustomer()),
                note.getCustomerOrderNumber(),
                note.getDeliveryDate(),
                note.getDeliveryAddress(),
                note.getAttention(),
                note.getAttentionPhone(),
                note.getContactPerson(),
                note.getContactPhone(),
                note.getPreparedBy(),
                note.getAuthorisedBy(),
                note.getNotes(),
                note.getWarrantyMonths(),
                note.getWarrantyExpiryDate(),
                note.getServiceDate(),
                note.getLastServiceDate(),
                note.getStatus() != DeliveryNoteStatus.CANCELLED
                        && note.getServiceDate() != null
                        && note.getServiceDate().isBefore(LocalDate.now()),
                note.getReceivedBy(),
                note.getDeliveredAt(),
                note.getCreatedAt(),
                note.getItems().stream()
                        .map(item -> {
                            InvoiceItem invoiceItem = item.getInvoiceItem();
                            return new DeliveryNoteItemResponse(
                                    item.getId(),
                                    item.getLineNumber(),
                                    invoiceItem.getId(),
                                    invoiceItem.getProduct().getId(),
                                    invoiceItem.getProductCode(),
                                    invoiceItem.getDescription(),
                                    invoiceItem.getUnit(),
                                    item.getQuantity(),
                                    item.getRemarks());
                        })
                        .toList()
        );
    }
}
