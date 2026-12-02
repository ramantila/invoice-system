package bytech.co.tz.invoice_system.modules.invoices.response;

// An invoice's LPO PDF, ready to send back as a download.
public record LpoFileDownload(String fileName, byte[] data) {}
