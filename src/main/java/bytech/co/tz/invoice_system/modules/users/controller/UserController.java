package bytech.co.tz.invoice_system.modules.users.controller;

import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import bytech.co.tz.invoice_system.common.response.HttpResponse;
import bytech.co.tz.invoice_system.modules.users.payload.ChangePasswordRequest;
import bytech.co.tz.invoice_system.modules.users.payload.UserRequest;
import bytech.co.tz.invoice_system.modules.users.response.UserResponse;
import bytech.co.tz.invoice_system.modules.users.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User management API")
public class UserController {
    private final UserService userService;

    @PreAuthorize("hasAuthority('USER_CREATE')")
    @PostMapping
    @Operation(summary = "Create a new user",
            description = "Registers a new user in a store (store_id is required), optionally assigned roles via role_ids. " +
                    "Fails with 400 if password is missing, 404 if a store or role does not exist, and 409 if " +
                    "the username or phone is already used by another active user.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Store or role not found"),
            @ApiResponse(responseCode = "409", description = "Username or phone already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<UserResponse>> create(@Valid @RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                new HttpResponse<>(true, "User created successfully.", HttpStatus.CREATED, userService.create(request)));
    }

    @PreAuthorize("hasAuthority('USER_VIEW')")
    @GetMapping
    @Operation(summary = "List users", description = "Returns all active (non-deleted) users sorted by name. Paged with page (0-based, default 0) and size (default 20, max 100); 400 if either is out of range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Users returned"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<PageResponse<UserResponse>>> findAll(
            @RequestParam(defaultValue = Paging.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = Paging.DEFAULT_SIZE) int size) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "Users retrieved successfully.", HttpStatus.OK, userService.findAll(page, size)));
    }

    @PreAuthorize("hasAuthority('USER_VIEW')")
    @GetMapping("/{id}")
    @Operation(summary = "Get a user by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User returned"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<UserResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "User retrieved successfully.", HttpStatus.OK, userService.findById(id)));
    }

    @PreAuthorize("hasAuthority('USER_UPDATE')")
    @PutMapping("/{id}")
    @Operation(summary = "Update a user",
            description = "Replaces the details, store and roles of an existing user. Password is ignored — use " +
                    "PATCH /users/{id}/change-password. Fails with 409 if the new username or phone is already used " +
                    "by another active user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "User, store or role not found"),
            @ApiResponse(responseCode = "409", description = "Username or phone already exists"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<UserResponse>> update(@PathVariable UUID id,
                                                             @Valid @RequestBody UserRequest request) {
        return ResponseEntity.ok(
                new HttpResponse<>(true, "User updated successfully.", HttpStatus.OK, userService.update(id, request)));
    }

    @PreAuthorize("hasAuthority('USER_DELETE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a user", description = "Soft-deletes the user (sets deleted_at).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User deleted"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> delete(@PathVariable UUID id) {
        userService.delete(id);
        return ResponseEntity.ok(new HttpResponse<>(true, "User deleted successfully.", HttpStatus.OK));
    }

    @PreAuthorize("hasAuthority('USER_UPDATE')")
    @PatchMapping("/{id}/change-password")
    @Operation(summary = "Reset a user's password",
            description = "Admin-driven reset — sets the new password directly, no current-password check.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password changed"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal Server Error")
    })
    public ResponseEntity<HttpResponse<Void>> changePassword(@PathVariable UUID id,
                                                             @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return ResponseEntity.ok(new HttpResponse<>(true, "Password changed successfully.", HttpStatus.OK));
    }
}
