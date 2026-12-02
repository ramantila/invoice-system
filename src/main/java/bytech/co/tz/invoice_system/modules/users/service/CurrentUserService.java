package bytech.co.tz.invoice_system.modules.users.service;

import bytech.co.tz.invoice_system.common.security.CurrentAuditor;
import bytech.co.tz.invoice_system.modules.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CurrentUserService {
    private final UserRepository userRepository;

    // "First Last" of the logged-in user, or null when nobody is logged in.
    // Used to default fields like "Prepared By" on documents.
    public String fullName() {
        String userId = CurrentAuditor.userId();
        if (userId == null) {
            return null;
        }
        try {
            return userRepository.findByIdAndDeletedAtIsNull(UUID.fromString(userId))
                    .map(user -> user.getFirstName() + " " + user.getLastName())
                    .orElse(null);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
