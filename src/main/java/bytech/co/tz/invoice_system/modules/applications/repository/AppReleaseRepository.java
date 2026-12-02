package bytech.co.tz.invoice_system.modules.applications.repository;

import bytech.co.tz.invoice_system.modules.applications.entity.AppPlatform;
import bytech.co.tz.invoice_system.modules.applications.entity.AppRelease;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AppReleaseRepository extends JpaRepository<AppRelease, UUID>, JpaSpecificationExecutor<AppRelease> {
    Optional<AppRelease> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByNameIgnoreCaseAndVersionIgnoreCaseAndPlatformAndDeletedAtIsNull(
            String name, String version, AppPlatform platform);

    boolean existsByNameIgnoreCaseAndVersionIgnoreCaseAndPlatformAndDeletedAtIsNullAndIdNot(
            String name, String version, AppPlatform platform, UUID id);

    // Newest upload of an app for a platform.
    Optional<AppRelease> findFirstByNameIgnoreCaseAndPlatformAndDeletedAtIsNullOrderByCreatedAtDesc(
            String name, AppPlatform platform);

    // Single UPDATE so concurrent downloads don't lose counts.
    @Modifying
    @Query("update AppRelease a set a.downloadCount = a.downloadCount + 1 where a.id = :id")
    void incrementDownloads(@Param("id") UUID id);
}
