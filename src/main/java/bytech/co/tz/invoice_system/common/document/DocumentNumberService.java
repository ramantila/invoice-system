package bytech.co.tz.invoice_system.common.document;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Hands out gap-free numbers like INV-2026-00042, restarting every year.
// The sequence row stays locked until the caller's transaction ends, so a
// rolled-back document gives its number back.
@Service
@RequiredArgsConstructor
public class DocumentNumberService {
    private final DocumentSequenceRepository documentSequenceRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public String next(String prefix) {
        return String.format("%s-%d-%05d", prefix, LocalDate.now().getYear(), nextValue(prefix));
    }

    // The bare counter for this prefix and year, for callers that format the number themselves.
    @Transactional(propagation = Propagation.MANDATORY)
    public long nextValue(String prefix) {
        String key = prefix + "-" + LocalDate.now().getYear();
        documentSequenceRepository.insertIfMissing(key);

        DocumentSequence sequence = documentSequenceRepository.findWithLockById(key)
                .orElseThrow(() -> new IllegalStateException("Document sequence missing: " + key));
        sequence.setLastNumber(sequence.getLastNumber() + 1);

        return sequence.getLastNumber();
    }
}
