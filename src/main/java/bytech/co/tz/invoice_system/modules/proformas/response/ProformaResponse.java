package bytech.co.tz.invoice_system.modules.proformas.response;

import bytech.co.tz.invoice_system.common.document.CustomerDetailsResponse;
import bytech.co.tz.invoice_system.modules.proformas.entity.ProformaStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProformaResponse(
        UUID id,
        String number,
        ProformaStatus status,
        UUID storeId,
        String storeName,
        // The saved customer, when one was picked.
        UUID customerId,
        CustomerDetailsResponse customer,
        LocalDate issueDate,
        LocalDate validUntil,
        // validUntil has passed and the proforma is still open.
        boolean expired,
        String notes,
        List<ProformaItemResponse> items,
        // Sum of line totals, after line discounts.
        BigDecimal subtotal,
        // Null when a fixed discount amount was given.
        BigDecimal discountPercent,
        // Discount on the subtotal (on top of any line discounts).
        BigDecimal discountAmount,
        // Subtotal less discount; VAT is charged on this.
        BigDecimal netAmount,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        // Set once converted.
        UUID invoiceId,
        String invoiceNumber
) {}
