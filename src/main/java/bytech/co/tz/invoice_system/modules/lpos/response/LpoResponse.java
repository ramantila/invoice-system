package bytech.co.tz.invoice_system.modules.lpos.response;

import bytech.co.tz.invoice_system.modules.lpos.entity.LpoStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record LpoResponse(
        UUID id,
        String number,
        LpoStatus status,
        UUID storeId,
        String storeName,
        LocalDate issueDate,
        String currency,
        String quotationReference,
        String buyerName,
        String buyerAddress,
        String buyerContact,
        // The saved supplier, when one was picked.
        UUID supplierId,
        SupplierDetailsResponse supplier,
        List<LpoItemResponse> items,
        // "Total Amount Due".
        BigDecimal totalAmount,
        String terms,
        String preparedBy,
        String approvedBy,
        Instant approvedAt,
        Instant receivedAt,
        Instant createdAt
) {}
