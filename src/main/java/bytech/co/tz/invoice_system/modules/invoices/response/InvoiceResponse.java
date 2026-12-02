package bytech.co.tz.invoice_system.modules.invoices.response;

import bytech.co.tz.invoice_system.common.document.CustomerDetailsResponse;
import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(
        UUID id,
        String number,
        InvoiceStatus status,
        UUID storeId,
        String storeName,
        // The saved customer, when one was picked.
        UUID customerId,
        CustomerDetailsResponse customer,
        LocalDate issueDate,
        LocalDate dueDate,
        // Issued, unpaid and past its due date.
        boolean overdue,
        UUID proformaId,
        String proformaNumber,
        // The customer's LPO number.
        String lpoNumber,
        // The uploaded LPO PDF; all null when none is uploaded. Download it from GET /invoices/{id}/lpo-file.
        String lpoFileName,
        Long lpoFileSize,
        Instant lpoFileUploadedAt,
        String notes,
        List<InvoiceItemResponse> items,
        BigDecimal subtotal,
        // Null when a fixed discount amount was given.
        BigDecimal discountPercent,
        BigDecimal discountAmount,
        // Subtotal less discount; VAT is charged on this.
        BigDecimal netAmount,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        // Every line fully delivered.
        boolean fullyDelivered,
        Instant paidAt
) {}
