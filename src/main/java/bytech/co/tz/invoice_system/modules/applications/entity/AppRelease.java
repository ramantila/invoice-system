package bytech.co.tz.invoice_system.modules.applications.entity;

import bytech.co.tz.invoice_system.common.entity.CreatedAtUpdatedAtExtender;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

// An uploaded application build (installer), e.g. "Invoice App" 1.2.0 for ANDROID.
// The file itself is on disk (FileStorageService); this row holds its details.
@Entity
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "applications")
public class AppRelease extends CreatedAtUpdatedAtExtender {
    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    // e.g. 1.2.0 or 2026.12.1
    @Column(name = "version", nullable = false, length = 50)
    private String version;

    @Enumerated(EnumType.STRING)
    @Column(name = "platform", nullable = false, length = 20)
    private AppPlatform platform;

    @Column(name = "release_notes", columnDefinition = "TEXT")
    private String releaseNotes;

    // The uploader's file name (cleaned), used for the download.
    @Column(name = "file_name", nullable = false)
    private String fileName;

    // Path inside the storage folder; generated, never taken from the upload.
    @Column(name = "stored_name", nullable = false, unique = true)
    private String storedName;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    // Lets users check the download wasn't corrupted or tampered with.
    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Column(name = "download_count", nullable = false)
    @Builder.Default
    private long downloadCount = 0;

    @Column(name = "uploaded_by")
    private String uploadedBy;
}
