package bytech.co.tz.invoice_system.modules.applications.response;

import bytech.co.tz.invoice_system.modules.applications.entity.AppPlatform;

import java.time.Instant;
import java.util.UUID;

public record AppReleaseResponse(
        UUID id,
        String name,
        String version,
        AppPlatform platform,
        String releaseNotes,
        String fileName,
        long fileSize,
        String sha256,
        long downloadCount,
        String uploadedBy,
        Instant uploadedAt
) {}
