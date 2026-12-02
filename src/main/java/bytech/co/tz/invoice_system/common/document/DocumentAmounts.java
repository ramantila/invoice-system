package bytech.co.tz.invoice_system.common.document;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

// total = (subtotal - discount) + tax, where tax = (subtotal - discount) * taxRate / 100.
public record DocumentAmounts(
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal totalAmount
) {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public static DocumentAmounts calculate(List<BigDecimal> lineTotals, BigDecimal discountAmount, BigDecimal taxRate) {
        BigDecimal subtotal = subtotal(lineTotals);
        BigDecimal discount = scale(discountAmount);
        BigDecimal rate = scale(taxRate);

        if (discount.compareTo(subtotal) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "discount_amount cannot exceed the subtotal");
        }

        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal tax = taxable.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return new DocumentAmounts(subtotal, discount, rate, tax, taxable.add(tax));
    }

    // Discount given either as a fixed amount or as a percentage of the subtotal (not both);
    // a percentage is turned into an amount, rounded to 2 decimals.
    public static DocumentAmounts calculate(List<BigDecimal> lineTotals, BigDecimal discountAmount,
                                            BigDecimal discountPercent, BigDecimal taxRate) {
        if (discountPercent == null) {
            return calculate(lineTotals, discountAmount, taxRate);
        }
        if (discountAmount != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Send either discount_amount or discount_percent, not both");
        }
        BigDecimal discount = subtotal(lineTotals).multiply(discountPercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return calculate(lineTotals, discount, taxRate);
    }

    private static BigDecimal subtotal(List<BigDecimal> lineTotals) {
        return lineTotals.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2) : value.setScale(2, RoundingMode.HALF_UP);
    }
}
