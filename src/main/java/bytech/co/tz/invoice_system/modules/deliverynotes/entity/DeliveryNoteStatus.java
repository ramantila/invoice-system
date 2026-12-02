package bytech.co.tz.invoice_system.modules.deliverynotes.entity;

public enum DeliveryNoteStatus {
    // Quantities are reserved against the invoice but stock hasn't moved yet.
    PENDING,
    // Goods handed over; stock was deducted.
    DELIVERED,
    CANCELLED
}
