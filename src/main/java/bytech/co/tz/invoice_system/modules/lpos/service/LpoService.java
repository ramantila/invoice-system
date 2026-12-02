package bytech.co.tz.invoice_system.modules.lpos.service;

import bytech.co.tz.invoice_system.common.document.DocumentNumberService;
import bytech.co.tz.invoice_system.modules.lpos.entity.Lpo;
import bytech.co.tz.invoice_system.modules.lpos.entity.LpoItem;
import bytech.co.tz.invoice_system.modules.lpos.entity.LpoStatus;
import bytech.co.tz.invoice_system.modules.lpos.payload.*;
import bytech.co.tz.invoice_system.modules.lpos.repository.LpoRepository;
import bytech.co.tz.invoice_system.modules.lpos.response.LpoItemResponse;
import bytech.co.tz.invoice_system.modules.lpos.response.LpoResponse;
import bytech.co.tz.invoice_system.modules.lpos.response.SupplierDetailsResponse;
import bytech.co.tz.invoice_system.modules.products.entity.Product;
import bytech.co.tz.invoice_system.modules.products.repository.ProductRepository;
import bytech.co.tz.invoice_system.modules.stocks.service.StockService;
import bytech.co.tz.invoice_system.modules.store.entity.Store;
import bytech.co.tz.invoice_system.modules.store.repository.StoreRepository;
import bytech.co.tz.invoice_system.modules.suppliers.service.SupplierService;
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
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class LpoService {
    // Sequence key; the printed number is AVL-LPO-0001-26 (counter, then two-digit year).
    private static final String NUMBER_PREFIX = "LPO";
    private static final String DEFAULT_CURRENCY = "TZS";

    private final LpoRepository lpoRepository;
    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final StockService stockService;
    private final DocumentNumberService documentNumberService;
    private final CurrentUserService currentUserService;
    private final SupplierService supplierService;

    @Value("${app.lpo.number-prefix}")
    private String numberPrefix;

    @Value("${app.lpo.buyer.name}")
    private String defaultBuyerName;

    @Value("${app.lpo.buyer.address}")
    private String defaultBuyerAddress;

    @Value("${app.lpo.buyer.contact}")
    private String defaultBuyerContact;

    @Transactional
    public LpoResponse create(LpoRequest request) {
        Lpo lpo = Lpo.builder()
                .number(nextNumber())
                .status(LpoStatus.DRAFT)
                .build();
        apply(lpo, request);

        return toResponse(lpoRepository.save(lpo));
    }

    @Transactional(readOnly = true)
    public PageResponse<LpoResponse> findAll(UUID storeId, UUID supplierId, LpoStatus status, int page, int size) {
        Specification<Lpo> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.equal(storeId, "store", "id"),
                Specs.equal(supplierId, "linkedSupplier", "id"),
                Specs.equal(status, "status"));
        return PageResponse.of(lpoRepository.findAll(spec, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public LpoResponse findById(UUID id) {
        return toResponse(getActiveLpo(id));
    }

    @Transactional
    public LpoResponse update(UUID id, LpoRequest request) {
        Lpo lpo = getLockedLpo(id);
        requireStatus(lpo, "edited", LpoStatus.DRAFT);

        apply(lpo, request);

        return toResponse(lpoRepository.save(lpo));
    }

    // DRAFT → APPROVED: signed off by the Managing Director / CFO and ready to send to the supplier.
    @Transactional
    public LpoResponse approve(UUID id, LpoApproveRequest request) {
        Lpo lpo = getLockedLpo(id);
        requireStatus(lpo, "approved", LpoStatus.DRAFT);

        String approvedBy = request == null ? null : trimToNull(request.approvedBy());
        lpo.setApprovedBy(approvedBy != null ? approvedBy : currentUserService.fullName());
        lpo.setApprovedAt(Instant.now());
        lpo.setStatus(LpoStatus.APPROVED);

        return toResponse(lpoRepository.save(lpo));
    }

    // Goods arrived: adds them to the LPO's store stock. Can be done in several parts.
    @Transactional
    public LpoResponse receive(UUID id, LpoReceiveRequest request) {
        // Locked so two receipts at once can't both take the same outstanding quantity.
        Lpo lpo = getLockedLpo(id);
        requireStatus(lpo, "received", LpoStatus.APPROVED, LpoStatus.PARTIALLY_RECEIVED);

        Map<LpoItem, BigDecimal> receipts = new LinkedHashMap<>();
        if (request == null || request.items() == null || request.items().isEmpty()) {
            for (LpoItem item : lpo.getItems()) {
                if (item.remainingQuantity().signum() > 0) {
                    receipts.put(item, item.remainingQuantity());
                }
            }
        } else {
            Map<UUID, LpoItem> items = new HashMap<>();
            lpo.getItems().forEach(item -> items.put(item.getId(), item));

            for (LpoReceiveItemRequest line : request.items()) {
                LpoItem item = items.get(line.lpoItemId());
                if (item == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "LPO item " + line.lpoItemId() + " is not on this LPO");
                }
                if (receipts.containsKey(item)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "LPO item " + line.lpoItemId() + " is listed more than once");
                }
                if (line.quantity().compareTo(item.remainingQuantity()) > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Only " + item.remainingQuantity().toPlainString() + " " + item.getUnit() + " of "
                                    + item.getDescription() + " are still outstanding");
                }
                receipts.put(item, line.quantity());
            }
        }

        // Fixed order so concurrent receipts can't deadlock on stock rows.
        receipts.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().getProduct().getId()))
                .forEach(entry -> {
                    stockService.receive(lpo.getStore(), entry.getKey().getProduct().getId(), entry.getValue());
                    entry.getKey().setReceivedQuantity(entry.getKey().getReceivedQuantity().add(entry.getValue()));
                });

        boolean allReceived = lpo.getItems().stream().allMatch(item -> item.remainingQuantity().signum() <= 0);
        lpo.setStatus(allReceived ? LpoStatus.RECEIVED : LpoStatus.PARTIALLY_RECEIVED);
        if (allReceived) {
            lpo.setReceivedAt(Instant.now());
        }

        return toResponse(lpoRepository.save(lpo));
    }

    // Only before any goods have arrived; received stock stays put.
    @Transactional
    public LpoResponse cancel(UUID id) {
        Lpo lpo = getLockedLpo(id);
        requireStatus(lpo, "cancelled", LpoStatus.DRAFT, LpoStatus.APPROVED);

        lpo.setStatus(LpoStatus.CANCELLED);

        return toResponse(lpoRepository.save(lpo));
    }

    @Transactional
    public void delete(UUID id) {
        Lpo lpo = getLockedLpo(id);
        requireStatus(lpo, "deleted", LpoStatus.DRAFT);

        lpo.softDelete();
        lpoRepository.save(lpo);
    }

    private void apply(Lpo lpo, LpoRequest request) {
        Store store = storeRepository.findByIdAndDeletedAtIsNull(request.storeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
        String preparedBy = trimToNull(request.preparedBy());

        lpo.setStore(store);
        lpo.setIssueDate(request.issueDate() != null ? request.issueDate() : LocalDate.now());
        lpo.setCurrency(request.currency() == null ? DEFAULT_CURRENCY : request.currency().toUpperCase(Locale.ROOT));
        lpo.setQuotationReference(trimToNull(request.quotationReference()));
        lpo.setBuyerName(orDefault(request.buyerName(), defaultBuyerName));
        lpo.setBuyerAddress(orDefault(request.buyerAddress(), defaultBuyerAddress));
        lpo.setBuyerContact(orDefault(request.buyerContact(), defaultBuyerContact));
        supplierService.applyTo(lpo, request.supplierId(), request.supplier());
        lpo.setTerms(trimToNull(request.terms()));
        if (preparedBy != null) {
            lpo.setPreparedBy(preparedBy);
        } else if (lpo.getPreparedBy() == null) {
            lpo.setPreparedBy(currentUserService.fullName());
        }

        lpo.getItems().clear();
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        int lineNumber = 1;
        for (LpoItemRequest line : request.items()) {
            Product product = productRepository.findByIdAndDeletedAtIsNull(line.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Product not found: " + line.productId()));
            if (!product.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Product is deactivated: " + product.getName());
            }
            BigDecimal unitPrice = line.unitPrice() != null ? line.unitPrice() : product.getCostPrice();
            if (unitPrice == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "unit_price is required for " + product.getName() + " (it has no cost price)");
            }
            BigDecimal lineTotal = line.quantity().multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

            lpo.getItems().add(LpoItem.builder()
                    .lpo(lpo)
                    .lineNumber(lineNumber++)
                    .product(product)
                    .productCode(product.getCode())
                    .description(line.description() == null || line.description().isBlank()
                            ? product.getName()
                            : line.description().trim())
                    .unit(product.getUnit())
                    .quantity(line.quantity())
                    .unitPrice(unitPrice)
                    .lineTotal(lineTotal)
                    .build());
            total = total.add(lineTotal);
        }
        lpo.setTotalAmount(total);
    }

    private String nextNumber() {
        return String.format("%s-%04d-%02d", numberPrefix, documentNumberService.nextValue(NUMBER_PREFIX),
                LocalDate.now().getYear() % 100);
    }

    private void requireStatus(Lpo lpo, String action, LpoStatus... allowed) {
        for (LpoStatus status : allowed) {
            if (lpo.getStatus() == status) {
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This LPO is " + lpo.getStatus().name().toLowerCase().replace('_', ' ') + ", so it can't be " + action);
    }

    private Lpo getActiveLpo(UUID id) {
        return lpoRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LPO not found"));
    }

    private Lpo getLockedLpo(UUID id) {
        return lpoRepository.findWithLockByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LPO not found"));
    }

    private static String orDefault(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed : fallback;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private LpoResponse toResponse(Lpo lpo) {
        return new LpoResponse(
                lpo.getId(),
                lpo.getNumber(),
                lpo.getStatus(),
                lpo.getStore().getId(),
                lpo.getStore().getName(),
                lpo.getIssueDate(),
                lpo.getCurrency(),
                lpo.getQuotationReference(),
                lpo.getBuyerName(),
                lpo.getBuyerAddress(),
                lpo.getBuyerContact(),
                lpo.getLinkedSupplier() == null ? null : lpo.getLinkedSupplier().getId(),
                SupplierDetailsResponse.from(lpo.getSupplier()),
                lpo.getItems().stream()
                        .map(item -> new LpoItemResponse(
                                item.getId(),
                                item.getLineNumber(),
                                item.getProduct().getId(),
                                item.getProductCode(),
                                item.getDescription(),
                                item.getUnit(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getLineTotal(),
                                item.getReceivedQuantity(),
                                item.remainingQuantity()))
                        .toList(),
                lpo.getTotalAmount(),
                lpo.getTerms(),
                lpo.getPreparedBy(),
                lpo.getApprovedBy(),
                lpo.getApprovedAt(),
                lpo.getReceivedAt(),
                lpo.getCreatedAt()
        );
    }
}
