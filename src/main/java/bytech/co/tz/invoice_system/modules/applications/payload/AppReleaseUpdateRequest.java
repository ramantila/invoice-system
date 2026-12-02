package bytech.co.tz.invoice_system.modules.applications.payload;

import bytech.co.tz.invoice_system.modules.applications.entity.AppPlatform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Changes an upload's details; the file itself is replaced by uploading a new version.
public record AppReleaseUpdateRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150)
        String name,

        @NotBlank(message = "version is required")
        @Size(max = 50)
        String version,

        @NotNull(message = "platform is required")
        AppPlatform platform,

        @Size(max = 5000)
        String releaseNotes

)
{}
