package bytech.co.tz.invoice_system.modules.deliverynotes.repository;

import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteItem;
import bytech.co.tz.invoice_system.modules.deliverynotes.entity.DeliveryNoteStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public interface DeliveryNoteItemRepository extends JpaRepository<DeliveryNoteItem, UUID> {
    interface QuantityByStatus {
        UUID getInvoiceItemId();

        DeliveryNoteStatus getStatus();

        BigDecimal getQuantity();
    }

    // How much of an invoice line is already delivered, and how much is on
    // pending delivery notes (reserved, not yet delivered).
    record ItemProgress(BigDecimal delivered, BigDecimal pending) {
        public static final ItemProgress NONE = new ItemProgress(BigDecimal.ZERO, BigDecimal.ZERO);

        public BigDecimal allocated() {
            return delivered.add(pending);
        }
    }

    @Query("select i.invoiceItem.id as invoiceItemId, n.status as status, sum(i.quantity) as quantity " +
            "from DeliveryNoteItem i join i.deliveryNote n " +
            "where n.invoice.id in :invoiceIds and n.deletedAt is null and n.status <> :excluded " +
            "group by i.invoiceItem.id, n.status")
    List<QuantityByStatus> sumQuantities(@Param("invoiceIds") Collection<UUID> invoiceIds,
                                         @Param("excluded") DeliveryNoteStatus excluded);

    // Keyed by invoice item id; lines with nothing on a delivery note are absent.
    default Map<UUID, ItemProgress> progressByInvoiceItem(Collection<UUID> invoiceIds) {
        Map<UUID, ItemProgress> progress = new HashMap<>();
        if (invoiceIds.isEmpty()) {
            return progress;
        }
        for (QuantityByStatus row : sumQuantities(invoiceIds, DeliveryNoteStatus.CANCELLED)) {
            ItemProgress current = progress.getOrDefault(row.getInvoiceItemId(), ItemProgress.NONE);
            progress.put(row.getInvoiceItemId(), row.getStatus() == DeliveryNoteStatus.DELIVERED
                    ? new ItemProgress(current.delivered().add(row.getQuantity()), current.pending())
                    : new ItemProgress(current.delivered(), current.pending().add(row.getQuantity())));
        }
        return progress;
    }
}
