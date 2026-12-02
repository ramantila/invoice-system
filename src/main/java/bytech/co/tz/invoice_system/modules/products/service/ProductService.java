package bytech.co.tz.invoice_system.modules.products.service;

import bytech.co.tz.invoice_system.modules.products.entity.Product;
import bytech.co.tz.invoice_system.modules.products.payload.ProductRequest;
import bytech.co.tz.invoice_system.modules.products.repository.ProductRepository;
import bytech.co.tz.invoice_system.modules.products.response.ProductResponse;
import bytech.co.tz.invoice_system.modules.stocks.repository.StockRepository;
import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;
    private final StockRepository stockRepository;

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String code = request.code().trim();

        if (productRepository.existsByCodeIgnoreCaseAndDeletedAtIsNull(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product code already exists");
        }

        Product product = Product.builder()
                .active(request.active() == null || request.active())
                .build();
        apply(product, code, request);

        return toResponse(productRepository.save(product));
    }

    // activeOnly=true is for pickers (stock, invoices), so a deactivated
    // product can't be newly used.
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> findAll(boolean activeOnly, int page, int size) {
        Pageable pageable = Paging.of(page, size, Sort.by("name"));
        Page<Product> products = activeOnly
                ? productRepository.findAllByDeletedAtIsNullAndActiveTrue(pageable)
                : productRepository.findAllByDeletedAtIsNull(pageable);
        return PageResponse.of(products, this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(UUID id) {
        return toResponse(getActiveProduct(id));
    }

    @Transactional
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = getActiveProduct(id);
        String code = request.code().trim();

        if (productRepository.existsByCodeIgnoreCaseAndDeletedAtIsNullAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product code already exists");
        }

        apply(product, code, request);
        if (request.active() != null) {
            product.setActive(request.active());
        }

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void delete(UUID id) {
        Product product = getActiveProduct(id);

        if (stockRepository.existsByProduct_IdAndDeletedAtIsNull(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Product still has stock in one or more stores");
        }

        product.softDelete();
        productRepository.save(product);
    }

    private void apply(Product product, String code, ProductRequest request) {
        product.setName(request.name().trim());
        product.setCode(code);
        product.setDescription(trimToNull(request.description()));
        product.setUnit(request.unit().trim());
        product.setCostPrice(request.costPrice());
        product.setSellingPrice(request.sellingPrice());
    }

    private Product getActiveProduct(UUID id) {
        return productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getCode(),
                product.getDescription(),
                product.getUnit(),
                product.getCostPrice(),
                product.getSellingPrice(),
                product.isActive()
        );
    }
}
