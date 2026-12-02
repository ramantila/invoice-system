package bytech.co.tz.invoice_system.modules.invoices.repository;

import bytech.co.tz.invoice_system.modules.invoices.entity.InvoiceLpoFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceLpoFileRepository extends JpaRepository<InvoiceLpoFile, UUID> {
    Optional<InvoiceLpoFile> findByInvoice_Id(UUID invoiceId);
}
