package bytech.co.tz.invoice_system.modules.deliverynotes.response;

import bytech.co.tz.invoice_system.common.document.CustomerDetailsResponse;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DeliveryNoteResponse(
        UUID id,
        String number,
        DeliveryNoteStatus status,
        UUID invoiceId,
        String invoiceNumber,
        UUID storeId,
        String storeName,
        CustomerDetailsResponse customer,
        String customerOrderNumber,
        LocalDate deliveryDate,
        String deliveryAddress,
        String attention,
        String attentionPhone,
        String contactPerson,
        String contactPhone,
        String preparedBy,
        String authorisedBy,
        String notes,
        Integer warrantyMonths,
        LocalDate warrantyExpiryDate,
        // Next service due; moves 3 months on each time a service is recorded.
        LocalDate serviceDate,
        LocalDate lastServiceDate,
        // Service date has passed (and the note isn't cancelled).
        boolean serviceOverdue,
        String receivedBy,
        Instant deliveredAt,
        Instant createdAt,
        List<DeliveryNoteItemResponse> items
) {}
