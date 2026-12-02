package bytech.co.tz.invoice_system.modules.lpos.entity;

public enum LpoStatus {
    // Being written; can be edited or deleted.
    DRAFT,
    // Signed off and sent to the supplier; waiting for goods.
    APPROVED,
    // Some goods received into stock, more to come.
    PARTIALLY_RECEIVED,
    // Every line fully received into stock.
    RECEIVED,
    CANCELLED
}
