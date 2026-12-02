package bytech.co.tz.invoice_system.modules.proformas.entity;

public enum ProformaStatus {
    DRAFT,
    SENT,
    ACCEPTED,
    REJECTED,
    // Turned into an invoice; final.
    CONVERTED,
    CANCELLED
}
