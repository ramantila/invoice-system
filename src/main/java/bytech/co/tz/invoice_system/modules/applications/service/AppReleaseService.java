package bytech.co.tz.invoice_system.modules.applications.service;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.pagination.Specs;
import bytech.co.tz.invoice_system.common.storage.FileStorageService;
import bytech.co.tz.invoice_system.modules.applications.entity.AppPlatform;
import bytech.co.tz.invoice_system.modules.applications.entity.AppRelease;
import bytech.co.tz.invoice_system.modules.applications.payload.AppReleaseUpdateRequest;
import bytech.co.tz.invoice_system.modules.applications.repository.AppReleaseRepository;
import bytech.co.tz.invoice_system.modules.applications.response.AppFileDownload;
import bytech.co.tz.invoice_system.modules.applications.response.AppReleaseResponse;
import bytech.co.tz.invoice_system.modules.users.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppReleaseService {
    private static final String FOLDER = "applications";

    // Installer and package types that may be uploaded (checked on the file name's extension).
    private static final List<String> ALLOWED_EXTENSIONS = List.of(
            ".apk", ".aab", ".ipa", ".exe", ".msi", ".msix", ".dmg", ".pkg", ".deb", ".rpm", ".appimage",
            ".zip", ".jar", ".tar.gz");

    private final AppReleaseRepository appReleaseRepository;
    private final FileStorageService fileStorageService;
    private final CurrentUserService currentUserService;

    @Transactional
    public AppReleaseResponse upload(MultipartFile file, String name, String version, AppPlatform platform,
                                     String releaseNotes) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "file is required");
        }
        name = required(name, "name", 150);
        version = required(version, "version", 50);
        if (platform == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "platform is required");
        }
        if (releaseNotes != null && releaseNotes.length() > 5000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "releaseNotes must be at most 5000 characters");
        }
        requireUniqueVersion(name, version, platform, null);

        String fileName = cleanFileName(file.getOriginalFilename());
        String extension = ALLOWED_EXTENSIONS.stream()
                .filter(ext -> fileName.toLowerCase(Locale.ROOT).endsWith(ext))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Only application files can be uploaded: " + String.join(", ", ALLOWED_EXTENSIONS)));

        FileStorageService.StoredFile stored = fileStorageService.store(file, FOLDER, extension);
        // If saving the row fails, don't leave the file behind.
        afterRollback(() -> fileStorageService.delete(stored.storedName()));

        AppRelease release = appReleaseRepository.save(AppRelease.builder()
                .name(name)
                .version(version)
                .platform(platform)
                .releaseNotes(trimToNull(releaseNotes))
                .fileName(fileName)
                .storedName(stored.storedName())
                .fileSize(stored.size())
                .sha256(stored.sha256())
                .uploadedBy(currentUserService.fullName())
                .build());

        return toResponse(release);
    }

    // search matches name, version or file name; newest uploads first.
    @Transactional(readOnly = true)
    public PageResponse<AppReleaseResponse> findAll(String search, AppPlatform platform, int page, int size) {
        Specification<AppRelease> spec = Specification.allOf(
                Specs.notDeleted(),
                Specs.equal(platform, "platform"),
                Specs.search(search, "name", "version", "fileName"));
        return PageResponse.of(appReleaseRepository.findAll(spec,
                Paging.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))), this::toResponse);
    }

    @Transactional(readOnly = true)
    public AppReleaseResponse findById(UUID id) {
        return toResponse(getActive(id));
    }

    @Transactional(readOnly = true)
    public AppReleaseResponse findLatest(String name, AppPlatform platform) {
        return toResponse(appReleaseRepository
                .findFirstByNameIgnoreCaseAndPlatformAndDeletedAtIsNullOrderByCreatedAtDesc(name.trim(), platform)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No " + platform + " upload of " + name.trim())));
    }

    // Counts the download and hands back the file to stream.
    @Transactional
    public AppFileDownload download(UUID id) {
        AppRelease release = getActive(id);
        AppFileDownload file = new AppFileDownload(release.getFileName(), release.getFileSize(),
                fileStorageService.load(release.getStoredName()));
        appReleaseRepository.incrementDownloads(id);
        return file;
    }

    @Transactional
    public AppReleaseResponse update(UUID id, AppReleaseUpdateRequest request) {
        AppRelease release = getActive(id);
        String name = request.name().trim();
        String version = request.version().trim();
        requireUniqueVersion(name, version, request.platform(), id);

        release.setName(name);
        release.setVersion(version);
        release.setPlatform(request.platform());
        release.setReleaseNotes(trimToNull(request.releaseNotes()));

        return toResponse(appReleaseRepository.save(release));
    }

    // Soft-deletes the row and removes the file from disk once that is committed.
    @Transactional
    public void delete(UUID id) {
        AppRelease release = getActive(id);
        release.softDelete();
        appReleaseRepository.save(release);

        String storedName = release.getStoredName();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                fileStorageService.delete(storedName);
            }
        });
    }

    private void requireUniqueVersion(String name, String version, AppPlatform platform, UUID exceptId) {
        boolean taken = exceptId == null
                ? appReleaseRepository.existsByNameIgnoreCaseAndVersionIgnoreCaseAndPlatformAndDeletedAtIsNull(
                        name, version, platform)
                : appReleaseRepository.existsByNameIgnoreCaseAndVersionIgnoreCaseAndPlatformAndDeletedAtIsNullAndIdNot(
                        name, version, platform, exceptId);
        if (taken) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    name + " " + version + " for " + platform + " is already uploaded");
        }
    }

    private static void afterRollback(Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    action.run();
                }
            }
        });
    }

    private AppRelease getActive(UUID id) {
        return appReleaseRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
    }

    private static String required(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    field + " must be at most " + max + " characters");
        }
        return trimmed;
    }

    // Just the name part, with characters that could break a download header replaced.
    private static String cleanFileName(String original) {
        String name = original == null ? "" : original.replaceAll("^.*[/\\\\]", "")
                .replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        if (name.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file has no name");
        }
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private AppReleaseResponse toResponse(AppRelease release) {
        return new AppReleaseResponse(
                release.getId(),
                release.getName(),
                release.getVersion(),
                release.getPlatform(),
                release.getReleaseNotes(),
                release.getFileName(),
                release.getFileSize(),
                release.getSha256(),
                release.getDownloadCount(),
                release.getUploadedBy(),
                release.getCreatedAt());
    }
}
