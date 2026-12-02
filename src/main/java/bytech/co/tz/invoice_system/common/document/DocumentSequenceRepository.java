package bytech.co.tz.invoice_system.common.document;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DocumentSequenceRepository extends JpaRepository<DocumentSequence, String> {
    // Safe when two requests start a new year's sequence at the same time.
    @Modifying
    @Query(value = "INSERT INTO document_sequences (id, last_number) VALUES (:id, 0) ON CONFLICT (id) DO NOTHING",
            nativeQuery = true)
    void insertIfMissing(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DocumentSequence> findWithLockById(String id);
}
