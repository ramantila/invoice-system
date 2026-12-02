package bytech.co.tz.invoice_system.modules.invoices.service;

import bytech.co.tz.invoice_system.common.document.*;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNote;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteStatus;
import bytech.co.tz.invoice_system.modules.deliverynotes.repository.DeliveryNoteItemRepository;
import bytech.co.tz.invoice_system.modules.deliverynotes.repository.DeliveryNoteItemRepository.ItemProgress;
import bytech.co.tz.invoice_system.modules.deliverynotes.repository.DeliveryNoteRepository;
import bytech.co.tz.invoice_system.modules.invoices.entity.Invoice;
import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceItem;
import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceStatus;
import bytech.co.tz.invoice_system.modules.invoices.payload.InvoiceRequest;
import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceLpoFile;
import bytech.co.tz.invoice_system.modules.invoices.repository.InvoiceLpoFileRepository;
import bytech.co.tz.invoice_system.modules.invoices.repository.InvoiceRepository;
import bytech.co.tz.invoice_system.modules.invoices.response.LpoFileDownload;
import bytech.co.tz.invoice_system.modules.invoices.response.InvoiceItemResponse;
import bytech.co.tz.invoice_system.modules.invoices.response.InvoiceResponse;
import bytech.co.tz.invoice_system.modules.proformas.entity.Proforma;
import bytech.co.tz.invoice_system.modules.proformas.entity.ProformaItem;
import bytech.co.tz.invoice_system.modules.stocks.service.StockService;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Arrays;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceService {
    // Sequence key; the printed number is AVL-TI-0001-26 (counter, then two-digit year).
    private static final String NUMBER_PREFIX = "INV";

    private static final long MAX_LPO_FILE_BYTES = 10L * 1024 * 1024;
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

    private final InvoiceRepository invoiceRepository;
    private final InvoiceLpoFileRepository invoiceLpoFileRepository;
    private final StoreRepository storeRepository;
    private final DeliveryNoteRepository deliveryNoteRepository;
    private final DeliveryNoteItemRepository deliveryNoteItemRepository;
    private final DocumentLineResolver documentLineResolver;
    private final CustomerService customerService;
    private final DocumentNumberService documentNumberService;
    private final StockService stockService;

    @Value("${app.invoice.number-prefix}")
    private String numberPrefix;

    @Transactional
    public InvoiceResponse create(InvoiceRequest request) {
        Invoice invoice = Invoice.builder()
                .number(nextNumber())
                .status(InvoiceStatus.DRAFT)
                .build();
        apply(invoice, request);

        return toResponse(invoiceRepository.save(invoice));
    }

    // Used by ProformaService#convert: a draft invoice with the proforma's
    // customer, lines (priced after line discounts), document discount and tax, dated today. The lines are
    // deducted from the store's stock now (400 if any product is short).
    @Transactional
    public InvoiceResponse createFromProforma(Proforma proforma, String lpoNumber) {
        Invoice invoice = Invoice.builder()
                .number(nextNumber())
                .status(InvoiceStatus.DRAFT)
                .proforma(proforma)
                .store(proforma.getStore())
                .customer(proforma.getCustomer().copy())
                .linkedCustomer(proforma.getLinkedCustomer())
                .issueDate(LocalDate.now())
                .lpoNumber(trimToNull(lpoNumber))
                .notes(proforma.getNotes())
                .discountPercent(proforma.getDiscountPercent())
                .build();
        for (ProformaItem proformaItem : proforma.getItems()) {
            InvoiceItem item = InvoiceItem.builder().invoice(invoice).build();
            item.copyFrom(proformaItem);
            // The invoice line is priced after the proforma's line discount: the line total is
            // already net, and the unit price becomes line total ÷ quantity.
            if (proformaItem.getDiscountAmount().signum() > 0) {
                item.setUnitPrice(proformaItem.getLineTotal()
                        .divide(proformaItem.getQuantity(), 2, RoundingMode.HALF_UP));
            }
            invoice.getItems().add(item);
        }
        invoice.applyAmounts(proforma.amounts());

        stockService.deductLines(invoice.getStore().getId(), invoice.getItems());
        invoice.setStockDeducted(true);

        return toResponse(invoiceRepository.save(invoice));
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> findAll(UUID storeId, UUID customerId, InvoiceStatus status, int page, int size) {
        Specification<Invoice> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.equal(storeId, "store", "id"),
                Specs.equal(customerId, "linkedCustomer", "id"),
                Specs.equal(status, "status"));
        Page<Invoice> invoices = invoiceRepository.findAll(spec, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        Map<UUID, ItemProgress> progress = deliveryNoteItemRepository.progressByInvoiceItem(
                invoices.stream().map(Invoice::getId).toList());

        return PageResponse.of(invoices, invoice -> toResponse(invoice, progress));
    }

    @Transactional(readOnly = true)
    public InvoiceResponse findById(UUID id) {
        return toResponse(getActiveInvoice(id));
    }

    // Lookup by the printed number (e.g. AVL-TI-0001-26, any letter case), e.g. to fill in a delivery note.
    @Transactional(readOnly = true)
    public InvoiceResponse findByNumber(String number) {
        return toResponse(invoiceRepository.findByNumberIgnoreCaseAndDeletedAtIsNull(number.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No invoice with number " + number.trim())));
    }

    @Transactional
    public InvoiceResponse update(UUID id, InvoiceRequest request) {
        Invoice invoice = getActiveInvoice(id);
        requireStatus(invoice, "edited", InvoiceStatus.DRAFT);

        // Stock taken at conversion follows the edit: the old lines go back, the new lines come out.
        if (invoice.isStockDeducted()) {
            stockService.returnLines(invoice.getStore(), invoice.getItems());
        }
        apply(invoice, request);
        if (invoice.isStockDeducted()) {
            stockService.deductLines(invoice.getStore().getId(), invoice.getItems());
        }

        return toResponse(invoiceRepository.save(invoice));
    }

    // Finalises the invoice: it can no longer be edited, and goods can now be delivered against it.
    @Transactional
    public InvoiceResponse issue(UUID id) {
        Invoice invoice = getLockedInvoice(id);
        requireStatus(invoice, "issued", InvoiceStatus.DRAFT);

        invoice.setStatus(InvoiceStatus.ISSUED);

        return toResponse(invoiceRepository.save(invoice));
    }

    @Transactional
    public InvoiceResponse markPaid(UUID id) {
        Invoice invoice = getLockedInvoice(id);
        requireStatus(invoice, "marked as paid", InvoiceStatus.ISSUED);

        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(Instant.now());

        return toResponse(invoiceRepository.save(invoice));
    }

    // Pending delivery notes are cancelled with it. Not allowed once any goods were delivered.
    @Transactional
    public InvoiceResponse cancel(UUID id) {
        Invoice invoice = getLockedInvoice(id);
        requireStatus(invoice, "cancelled", InvoiceStatus.DRAFT, InvoiceStatus.ISSUED);

        if (deliveryNoteRepository.existsByInvoice_IdAndStatusAndDeletedAtIsNull(id, DeliveryNoteStatus.DELIVERED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Goods were already delivered against this invoice, so it can't be cancelled");
        }
        for (DeliveryNote note : deliveryNoteRepository.findAllByInvoice_IdAndStatusAndDeletedAtIsNull(
                id, DeliveryNoteStatus.PENDING)) {
            note.setStatus(DeliveryNoteStatus.CANCELLED);
            deliveryNoteRepository.save(note);
        }

        // Nothing was delivered (checked above), so all stock taken at conversion goes back.
        if (invoice.isStockDeducted()) {
            stockService.returnLines(invoice.getStore(), invoice.getItems());
            invoice.setStockDeducted(false);
        }
        invoice.setStatus(InvoiceStatus.CANCELLED);

        return toResponse(invoiceRepository.save(invoice));
    }

    @Transactional
    public void delete(UUID id) {
        Invoice invoice = getActiveInvoice(id);
        requireStatus(invoice, "deleted", InvoiceStatus.DRAFT);

        if (invoice.isStockDeducted()) {
            stockService.returnLines(invoice.getStore(), invoice.getItems());
            invoice.setStockDeducted(false);
        }
        invoice.softDelete();
        invoiceRepository.save(invoice);
    }

    // Saves the customer's LPO as a PDF on the invoice, replacing any earlier upload.
    @Transactional
    public InvoiceResponse uploadLpoFile(UUID id, MultipartFile file) {
        Invoice invoice = getActiveInvoice(id);
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This invoice is cancelled, so an LPO file can't be uploaded");
        }
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "file is required");
        }
        if (file.getSize() > MAX_LPO_FILE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The LPO file must be at most 10 MB");
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file could not be read");
        }
        // Checks the content itself, not just the name or the type the browser claims.
        if (data.length < PDF_SIGNATURE.length
                || !Arrays.equals(Arrays.copyOf(data, PDF_SIGNATURE.length), PDF_SIGNATURE)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The LPO file must be a PDF");
        }

        InvoiceLpoFile lpoFile = invoiceLpoFileRepository.findByInvoice_Id(id)
                .orElseGet(() -> InvoiceLpoFile.builder().invoice(invoice).build());
        lpoFile.setData(data);
        invoiceLpoFileRepository.save(lpoFile);

        invoice.setLpoFileName(safeFileName(file.getOriginalFilename(), invoice));
        invoice.setLpoFileSize((long) data.length);
        invoice.setLpoFileUploadedAt(Instant.now());

        return toResponse(invoiceRepository.save(invoice));
    }

    @Transactional(readOnly = true)
    public LpoFileDownload getLpoFile(UUID id) {
        Invoice invoice = getActiveInvoice(id);
        InvoiceLpoFile lpoFile = invoiceLpoFileRepository.findByInvoice_Id(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No LPO file has been uploaded for this invoice"));
        return new LpoFileDownload(invoice.getLpoFileName(), lpoFile.getData());
    }

    @Transactional
    public InvoiceResponse deleteLpoFile(UUID id) {
        Invoice invoice = getActiveInvoice(id);
        InvoiceLpoFile lpoFile = invoiceLpoFileRepository.findByInvoice_Id(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No LPO file has been uploaded for this invoice"));
        invoiceLpoFileRepository.delete(lpoFile);

        invoice.setLpoFileName(null);
        invoice.setLpoFileSize(null);
        invoice.setLpoFileUploadedAt(null);

        return toResponse(invoiceRepository.save(invoice));
    }

    // Just the name part, with characters that could break a download header removed; ends in .pdf.
    private static String safeFileName(String original, Invoice invoice) {
        String name = original == null ? "" : original.replaceAll("^.*[/\\\\]", "")
                .replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        if (name.isEmpty() || name.equals(".pdf")) {
            name = "LPO-" + invoice.getNumber();
        }
        if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
            name = name + ".pdf";
        }
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    private void apply(Invoice invoice, InvoiceRequest request) {
        LocalDate issueDate = request.issueDate() != null ? request.issueDate() : LocalDate.now();
        if (request.dueDate() != null && request.dueDate().isBefore(issueDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "due_date cannot be before issue_date");
        }

        List<DocumentLineResolver.ResolvedLine> lines = documentLineResolver.resolve(request.items());

        invoice.setStore(getActiveStore(request.storeId()));
        customerService.applyTo(invoice, request.customerId(), request.customer());
        invoice.setIssueDate(issueDate);
        invoice.setDueDate(request.dueDate());
        invoice.setLpoNumber(trimToNull(request.lpoNumber()));
        invoice.setNotes(trimToNull(request.notes()));

        invoice.getItems().clear();
        for (DocumentLineResolver.ResolvedLine line : lines) {
            InvoiceItem item = InvoiceItem.builder().invoice(invoice).build();
            item.copyFrom(line);
            invoice.getItems().add(item);
        }
        invoice.applyAmounts(DocumentAmounts.calculate(
                lines.stream().map(DocumentLineResolver.ResolvedLine::lineTotal).toList(),
                request.discountAmount(), request.discountPercent(), request.taxRate()));
        invoice.setDiscountPercent(request.discountPercent() == null
                ? null
                : request.discountPercent().setScale(2, RoundingMode.HALF_UP));
    }

    private String nextNumber() {
        return String.format("%s-%04d-%02d", numberPrefix, documentNumberService.nextValue(NUMBER_PREFIX),
                LocalDate.now().getYear() % 100);
    }

    private void requireStatus(Invoice invoice, String action, InvoiceStatus... allowed) {
        for (InvoiceStatus status : allowed) {
            if (invoice.getStatus() == status) {
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This invoice is " + invoice.getStatus().name().toLowerCase() + ", so it can't be " + action);
    }

    private Invoice getActiveInvoice(UUID id) {
        return invoiceRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));
    }

    private Invoice getLockedInvoice(UUID id) {
        return invoiceRepository.findWithLockByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));
    }

    private Store getActiveStore(UUID storeId) {
        return storeRepository.findByIdAndDeletedAtIsNull(storeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        return toResponse(invoice, deliveryNoteItemRepository.progressByInvoiceItem(List.of(invoice.getId())));
    }

    public InvoiceResponse toResponse(Invoice invoice, Map<UUID, ItemProgress> progress) {
        List<InvoiceItemResponse> items = invoice.getItems().stream()
                .map(item -> {
                    ItemProgress itemProgress = progress.getOrDefault(item.getId(), ItemProgress.NONE);
                    return new InvoiceItemResponse(
                            item.getId(),
                            item.getLineNumber(),
                            item.getProduct().getId(),
                            item.getProductCode(),
                            item.getDescription(),
                            item.getUnit(),
                            item.getQuantity(),
                            item.getUnitPrice(),
                            item.getLineTotal(),
                            item.getSerialNumbers(),
                            itemProgress.delivered(),
                            item.getQuantity().subtract(itemProgress.allocated())
                    );
                })
                .toList();
        boolean fullyDelivered = items.stream()
                .allMatch(item -> item.deliveredQuantity().compareTo(item.quantity()) >= 0);
        boolean overdue = invoice.getStatus() == InvoiceStatus.ISSUED
                && invoice.getDueDate() != null
                && invoice.getDueDate().isBefore(LocalDate.now());
        Proforma proforma = invoice.getProforma();

        return new InvoiceResponse(
                invoice.getId(),
                invoice.getNumber(),
                invoice.getStatus(),
                invoice.getStore().getId(),
                invoice.getStore().getName(),
                invoice.getLinkedCustomer() == null ? null : invoice.getLinkedCustomer().getId(),
                CustomerDetailsResponse.from(invoice.getCustomer()),
                invoice.getIssueDate(),
                invoice.getDueDate(),
                overdue,
                proforma == null ? null : proforma.getId(),
                proforma == null ? null : proforma.getNumber(),
                invoice.getLpoNumber(),
                invoice.getLpoFileName(),
                invoice.getLpoFileSize(),
                invoice.getLpoFileUploadedAt(),
                invoice.getNotes(),
                items,
                invoice.getSubtotal(),
                invoice.getDiscountPercent(),
                invoice.getDiscountAmount(),
                invoice.getSubtotal().subtract(invoice.getDiscountAmount()),
                invoice.getTaxRate(),
                invoice.getTaxAmount(),
                invoice.getTotalAmount(),
                fullyDelivered,
                invoice.getPaidAt()
        );
    }
}
