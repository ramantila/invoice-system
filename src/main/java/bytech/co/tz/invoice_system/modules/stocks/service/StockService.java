package bytech.co.tz.invoice_system.modules.stocks.service;

import bytech.co.tz.invoice_system.common.document.LineItem;
import bytech.co.tz.invoice_system.modules.products.entity.Product;
import bytech.co.tz.invoice_system.modules.products.repository.ProductRepository;
import bytech.co.tz.invoice_system.modules.stocks.entity.Stock;
import bytech.co.tz.invoice_system.modules.stocks.payload.StockAdjustRequest;
import bytech.co.tz.invoice_system.modules.stocks.payload.StockRequest;
import bytech.co.tz.invoice_system.modules.stocks.payload.StockUpdateRequest;
import bytech.co.tz.invoice_system.modules.stocks.repository.StockRepository;
import bytech.co.tz.invoice_system.modules.stocks.response.StockResponse;
import bytech.co.tz.invoice_system.modules.store.entity.Store;
import bytech.co.tz.invoice_system.modules.store.repository.StoreRepository;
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

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockService {
    private final StockRepository stockRepository;
    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;

    @Transactional
    public StockResponse create(StockRequest request) {
        Store store = getActiveStore(request.storeId());
        Product product = getActiveProduct(request.productId());

        if (!product.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is deactivated");
        }
        if (stockRepository.existsByStore_IdAndProduct_IdAndDeletedAtIsNull(store.getId(), product.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This store already has a stock record for this product");
        }

        Stock stock = Stock.builder()
                .store(store)
                .product(product)
                .quantity(request.quantity())
                .reorderLevel(request.reorderLevel())
                .build();

        return toResponse(stockRepository.save(stock));
    }

    @Transactional(readOnly = true)
    public PageResponse<StockResponse> findAll(UUID storeId, UUID productId, boolean lowStockOnly, int page, int size) {
        Specification<Stock> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.equal(storeId, "store", "id"),
                Specs.equal(productId, "product", "id"),
                (root, query, cb) -> cb.and(
                        cb.isNull(root.get("store").get("deletedAt")),
                        cb.isNull(root.get("product").get("deletedAt"))),
                (root, query, cb) -> !lowStockOnly ? cb.conjunction() : cb.and(
                        cb.isNotNull(root.get("reorderLevel")),
                        cb.lessThanOrEqualTo(root.get("quantity"), root.get("reorderLevel"))));
        return PageResponse.of(stockRepository.findAll(spec, Paging.of(page, size, Sort.by("store.name", "product.name"))),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public StockResponse findById(UUID id) {
        return toResponse(getActiveStock(id));
    }

    @Transactional
    public StockResponse update(UUID id, StockUpdateRequest request) {
        Stock stock = getLockedStock(id);
        stock.setQuantity(request.quantity());
        stock.setReorderLevel(request.reorderLevel());

        return toResponse(stockRepository.save(stock));
    }

    @Transactional
    public StockResponse adjust(UUID id, StockAdjustRequest request) {
        Stock stock = getLockedStock(id);
        BigDecimal newQuantity = stock.getQuantity().add(request.change());

        if (newQuantity.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Not enough stock: only " + stock.getQuantity().toPlainString() + " "
                            + stock.getProduct().getUnit() + " available");
        }

        stock.setQuantity(newQuantity);
        return toResponse(stockRepository.save(stock));
    }

    // Fails with 400, listing every short product, unless the store has enough
    // on hand for all the lines. A product on several lines is checked against
    // the lines' combined quantity.
    @Transactional(readOnly = true)
    public void requireAvailable(UUID storeId, Collection<? extends LineItem> lines) {
        Map<UUID, BigDecimal> needed = new LinkedHashMap<>();
        Map<UUID, String> names = new HashMap<>();
        for (LineItem line : lines) {
            UUID productId = line.getProduct().getId();
            needed.merge(productId, line.getQuantity(), BigDecimal::add);
            names.putIfAbsent(productId, line.getDescription());
        }

        Map<UUID, BigDecimal> onHand = stockRepository.findAllByStore_IdAndDeletedAtIsNull(storeId)
                .stream()
                .collect(Collectors.toMap(stock -> stock.getProduct().getId(), Stock::getQuantity));

        List<String> shortages = new ArrayList<>();
        needed.forEach((productId, quantity) -> {
            BigDecimal available = onHand.getOrDefault(productId, BigDecimal.ZERO.setScale(2));
            if (available.compareTo(quantity) < 0) {
                shortages.add(names.get(productId) + " (needs " + quantity.toPlainString()
                        + ", only " + available.toPlainString() + " available)");
            }
        });

        if (!shortages.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Not enough stock: " + String.join("; ", shortages));
        }
    }

    // Takes a document's lines out of a store's stock, all or nothing: fails with 400
    // listing every short product. A product on several lines is deducted once, combined.
    @Transactional
    public void deductLines(UUID storeId, Collection<? extends LineItem> lines) {
        requireAvailable(storeId, lines);
        Map<UUID, String> names = new HashMap<>();
        lines.forEach(line -> names.putIfAbsent(line.getProduct().getId(), line.getDescription()));
        combine(lines).forEach((productId, quantity) ->
                deduct(storeId, productId, names.get(productId), quantity));
    }

    // Puts a document's lines back into a store's stock (when an invoice that took stock is
    // edited, cancelled or deleted).
    @Transactional
    public void returnLines(Store store, Collection<? extends LineItem> lines) {
        combine(lines).forEach((productId, quantity) -> receive(store, productId, quantity));
    }

    // Quantity per product, in product id order so concurrent callers lock rows in the same order.
    private static Map<UUID, BigDecimal> combine(Collection<? extends LineItem> lines) {
        Map<UUID, BigDecimal> quantities = new TreeMap<>();
        lines.forEach(line -> quantities.merge(line.getProduct().getId(), line.getQuantity(), BigDecimal::add));
        return quantities;
    }

    // Takes goods out of a store's stock (used when a delivery note is delivered).
    // Callers deducting several products should go in a fixed order (e.g. by
    // product id) so concurrent deliveries can't deadlock on the row locks.
    @Transactional
    public void deduct(UUID storeId, UUID productId, String productName, BigDecimal quantity) {
        Stock stock = stockRepository.findWithLockByStore_IdAndProduct_IdAndDeletedAtIsNull(storeId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No stock of " + productName + " in this store"));

        if (stock.getQuantity().compareTo(quantity) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Not enough stock of " + productName + ": only " + stock.getQuantity().toPlainString()
                            + " available, " + quantity.toPlainString() + " needed");
        }

        stock.setQuantity(stock.getQuantity().subtract(quantity));
        stockRepository.save(stock);
    }

    // Puts goods into a store's stock (used when an LPO is received), creating the
    // stock record if the store has never held the product. Callers receiving several
    // products should go in a fixed order (e.g. by product id) to avoid deadlocks.
    @Transactional
    public void receive(Store store, UUID productId, BigDecimal quantity) {
        Optional<Stock> existing = stockRepository.findWithLockByStore_IdAndProduct_IdAndDeletedAtIsNull(
                store.getId(), productId);
        if (existing.isEmpty()) {
            // Two receipts creating the same record at once: the second waits here, then finds it.
            Product product = productRepository.findWithLockById(productId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
            existing = stockRepository.findWithLockByStore_IdAndProduct_IdAndDeletedAtIsNull(store.getId(), productId);
            if (existing.isEmpty()) {
                stockRepository.save(Stock.builder()
                        .store(store)
                        .product(product)
                        .quantity(quantity)
                        .build());
                return;
            }
        }

        Stock stock = existing.get();
        stock.setQuantity(stock.getQuantity().add(quantity));
        stockRepository.save(stock);
    }

    @Transactional
    public void delete(UUID id) {
        Stock stock = getActiveStock(id);
        stock.softDelete();
        stockRepository.save(stock);
    }

    private boolean isLow(Stock stock) {
        return stock.getReorderLevel() != null && stock.getQuantity().compareTo(stock.getReorderLevel()) <= 0;
    }

    private Stock getActiveStock(UUID id) {
        return stockRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock not found"));
    }

    private Stock getLockedStock(UUID id) {
        return stockRepository.findWithLockByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock not found"));
    }

    private Store getActiveStore(UUID storeId) {
        return storeRepository.findByIdAndDeletedAtIsNull(storeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
    }

    private Product getActiveProduct(UUID productId) {
        return productRepository.findByIdAndDeletedAtIsNull(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private StockResponse toResponse(Stock stock) {
        return new StockResponse(
                stock.getId(),
                stock.getStore().getId(),
                stock.getStore().getName(),
                stock.getProduct().getId(),
                stock.getProduct().getName(),
                stock.getProduct().getCode(),
                stock.getProduct().getUnit(),
                stock.getQuantity(),
                stock.getReorderLevel(),
                isLow(stock)
        );
    }
}
