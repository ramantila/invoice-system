package bytech.co.tz.invoice_system.modules.applications.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.applications.entity.AppPlatform;
import bytech.co.tz.invoice_system.modules.applications.payload.AppReleaseUpdateRequest;
import bytech.co.tz.invoice_system.modules.applications.response.AppFileDownload;
import bytech.co.tz.invoice_system.modules.applications.response.AppReleaseResponse;
import bytech.co.tz.invoice_system.modules.applications.service.AppReleaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
@Tag(name = "Applications", description = "Upload application builds (installers) and download them")
public class AppReleaseController {
    private final AppReleaseService appReleaseService;

    @PreAuthorize("hasAuthority('APPLICATION_CREATE')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload an application",
            description = "multipart/form-data: file (the installer: .apk, .aab, .ipa, .exe, .msi, .msix, .dmg, " +
                    ".pkg, .deb, .rpm, .appimage, .zip, .jar or .tar.gz; max 500 MB), name, version, platform " +
                    "(ANDROID, IOS, WINDOWS, MACOS, LINUX, OTHER) and optional releaseNotes. Fails with 400 if a " +
                    "field is missing or the file type isn't allowed, 409 if that name + version + platform is " +
                    "already uploaded, and 413 if the file is too large.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Application uploaded"),
            @ApiResponse(responseCode = "400", description = "Validation failed or file type not allowed"),
            @ApiResponse(responseCode = "409", description = "That version is already uploaded"),
            @ApiResponse(responseCode = "413", description = "File too large"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<AppReleaseResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("name") String name,
            @RequestParam("version") String version,
            @RequestParam("platform") AppPlatform platform,
            @RequestParam(value = "releaseNotes", required = false) String releaseNotes) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new HttpResponse<>(true,
                "Application uploaded successfully.", HttpStatus.CREATED,
                appReleaseService.upload(file, name, version, platform, releaseNotes)));
    }

    @PreAuthorize("hasAuthority('APPLICATION_VIEW')")
    @GetMapping
    @Operation(summary = "List applications",
            description = "Newest uploads first. search matches name, version or file name; filter by platform. " +
                    "Paged with page (0-based, default 0) and size (default 20, max 100).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Applications returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<AppReleaseResponse>>> findAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AppPlatform platform,
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Applications retrieved successfully.", HttpStatus.OK,
                appReleaseService.findAll(search, platform, page, size)));
    }

    @PreAuthorize("hasAuthority('APPLICATION_VIEW')")
    @GetMapping("/latest")
    @Operation(summary = "Latest upload of an application for a platform",
            description = "e.g. ?name=Invoice App&platform=ANDROID. 404 if there is none.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Application returned"),
            @ApiResponse(responseCode = "404", description = "No upload for that name and platform"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<AppReleaseResponse>> findLatest(@RequestParam String name,
                                                                       @RequestParam AppPlatform platform) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Application retrieved successfully.", HttpStatus.OK,
                appReleaseService.findLatest(name, platform)));
    }

    @PreAuthorize("hasAuthority('APPLICATION_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get an application's details")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Application returned"),
            @ApiResponse(responseCode = "404", description = "Application not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<AppReleaseResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Application retrieved successfully.", HttpStatus.OK,
                appReleaseService.findById(id)));
    }

    @PreAuthorize("hasAuthority('APPLICATION_VIEW')")
    @GetMapping("/{id}/download")
    @Operation(summary = "Download an application",
            description = "Streams the file as an attachment and adds one to its download count.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "File returned"),
            @ApiResponse(responseCode = "404", description = "Application or its file not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<Resource> download(@PathVariable UUID id) {
        AppFileDownload file = appReleaseService.download(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(file.fileSize())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }

    @PreAuthorize("hasAuthority('APPLICATION_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Edit an application's details",
            description = "Changes name, version, platform and release notes; to replace the file, upload a new " +
                    "version. 409 if the new name + version + platform is already uploaded.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Application updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Application not found"),
            @ApiResponse(responseCode = "409", description = "That version is already uploaded"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<AppReleaseResponse>> update(@PathVariable UUID id,
                                                                   @Valid @RequestBody AppReleaseUpdateRequest request) {
        return ResponseEntity.ok(new HttpResponse<>(true, "Application updated successfully.", HttpStatus.OK,
                appReleaseService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('APPLICATION_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an application", description = "Removes it from the list and deletes its file.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Application deleted"),
            @ApiResponse(responseCode = "404", description = "Application not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        appReleaseService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "Application deleted successfully.", HttpStatus.OK));
    }
}
