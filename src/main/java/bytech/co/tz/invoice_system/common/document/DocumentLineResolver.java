package bytech.co.tz.invoice_system.common.document;

import bytech.co.tz.invoice_system.modules.products.entity.Product;
import bytech.co.tz.invoice_system.modules.products.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

// Turns requested lines into priced lines: checks each product, fills in the
// default price and description, and computes the line total.
@Component
@RequiredArgsConstructor
public class DocumentLineResolver {
    private final ProductRepository productRepository;

    public record ResolvedLine(
            int lineNumber,
            Product product,
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            String serialNumbers
    ) {}

    public List<ResolvedLine> resolve(List<LineItemRequest> requests) {
        List<ResolvedLine> lines = new ArrayList<>();
        int lineNumber = 1;
        for (LineItemRequest request : requests) {
            Product product = productRepository.findByIdAndDeletedAtIsNull(request.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Product not found: " + request.productId()));
            if (!product.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Product is deactivated: " + product.getName());
            }

            BigDecimal unitPrice = request.unitPrice() != null ? request.unitPrice() : product.getSellingPrice();
            String description = request.description() == null || request.description().isBlank()
                    ? product.getName()
                    : request.description().trim();
            BigDecimal lineTotal = request.quantity().multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

            String serialNumbers = request.serialNumbers() == null || request.serialNumbers().isBlank()
                    ? null
                    : request.serialNumbers().trim();

            lines.add(new ResolvedLine(lineNumber++, product, description, request.quantity(), unitPrice, lineTotal,
                    serialNumbers));
        }
        return lines;
    }
}
