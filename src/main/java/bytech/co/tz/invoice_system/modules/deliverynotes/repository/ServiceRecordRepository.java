package bytech.co.tz.invoice_system.modules.deliverynotes.repository;

import bytech.co.tz.invoice_system.modules.deliverynotes.entity.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ServiceRecordRepository extends JpaRepository<ServiceRecord, UUID> {
    List<ServiceRecord> findAllByDeliveryNote_IdAndDeletedAtIsNullOrderByServiceDateAscCreatedAtAsc(UUID deliveryNoteId);
}
