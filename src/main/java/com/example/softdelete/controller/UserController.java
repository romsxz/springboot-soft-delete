package com.example.softdelete.controller;

import com.example.softdelete.dto.UserRequest;
import com.example.softdelete.dto.UserResponse;
import com.example.softdelete.exception.ErrorResponse;
import com.example.softdelete.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(
    name = "User Management",
    description = "Full lifecycle CRUD with soft delete, restore, and hard delete support"
)
public class UserController {

    private final UserService userService;

    // ─────────────────────────────────────────────────────────
    // CREATE
    // ─────────────────────────────────────────────────────────

    @PostMapping
    @Operation(
        summary = "Create a new user",
        description = "Creates a new active user. The record is immediately visible in all active-user queries."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "User created successfully",
            content = @Content(schema = @Schema(implementation = UserResponse.class))),
        @ApiResponse(responseCode = "400", description = "Validation failed",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    // ─────────────────────────────────────────────────────────
    // READ — Active users
    // ─────────────────────────────────────────────────────────

    @GetMapping
    @Operation(
        summary = "Get all active users",
        description = "Returns all users where `deleted_at IS NULL`. Soft-deleted users are automatically excluded by @SQLRestriction."
    )
    @ApiResponse(responseCode = "200", description = "Active users retrieved",
        content = @Content(array = @ArraySchema(schema = @Schema(implementation = UserResponse.class))))
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    @Operation(
        summary = "Get active user by ID",
        description = "Returns a specific user by ID only if they are not soft-deleted."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User found",
            content = @Content(schema = @Schema(implementation = UserResponse.class))),
        @ApiResponse(responseCode = "404", description = "User not found or has been soft-deleted",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<UserResponse> getUserById(
        @Parameter(description = "ID of the user to retrieve", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    // ─────────────────────────────────────────────────────────
    // UPDATE
    // ─────────────────────────────────────────────────────────

    @PutMapping("/{id}")
    @Operation(
        summary = "Update an active user",
        description = "Updates the fields of an existing, non-deleted user."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User updated successfully",
            content = @Content(schema = @Schema(implementation = UserResponse.class))),
        @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<UserResponse> updateUser(
        @Parameter(description = "ID of the user to update", example = "1") @PathVariable Long id,
        @Valid @RequestBody UserRequest request) {
        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    // ─────────────────────────────────────────────────────────
    // SOFT DELETE
    // ─────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    @Operation(
        summary = "Soft delete a user",
        description = "Logically deletes a user by setting `deleted_at = CURRENT_TIMESTAMP`. " +
            "The database row is **preserved**. The user disappears from all normal queries but can be restored."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "User soft-deleted successfully"),
        @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> softDeleteUser(
        @Parameter(description = "ID of the user to soft-delete", example = "1") @PathVariable Long id) {
        userService.softDeleteUser(id);
        return ResponseEntity.noContent().build();
    }

    // ─────────────────────────────────────────────────────────
    // RESTORE
    // ─────────────────────────────────────────────────────────

    @PatchMapping("/{id}/restore")
    @Operation(
        summary = "Restore a soft-deleted user",
        description = "Reverses a soft delete by setting `deleted_at = NULL`. " +
            "The user becomes active and visible in all normal queries again."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User restored successfully",
            content = @Content(schema = @Schema(implementation = UserResponse.class))),
        @ApiResponse(responseCode = "404", description = "No soft-deleted user found with this ID",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<UserResponse> restoreUser(
        @Parameter(description = "ID of the soft-deleted user to restore", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(userService.restoreUser(id));
    }

    // ─────────────────────────────────────────────────────────
    // READ — Deleted users (audit / admin)
    // ─────────────────────────────────────────────────────────

    @GetMapping("/deleted")
    @Operation(
        summary = "Get all soft-deleted users",
        description = "Returns all users where `deleted_at IS NOT NULL`. " +
            "Uses a native query to bypass @SQLRestriction. Useful for audit views and admin dashboards."
    )
    @ApiResponse(responseCode = "200", description = "Soft-deleted users retrieved",
        content = @Content(array = @ArraySchema(schema = @Schema(implementation = UserResponse.class))))
    public ResponseEntity<List<UserResponse>> getAllDeletedUsers() {
        return ResponseEntity.ok(userService.getAllDeletedUsers());
    }

    // ─────────────────────────────────────────────────────────
    // HARD DELETE (Permanent)
    // ─────────────────────────────────────────────────────────

    @DeleteMapping("/{id}/hard")
    @Operation(
        summary = "Hard delete a user (permanent)",
        description = "**Permanently removes** the user row from the database. " +
            "This action is **irreversible** and bypasses soft delete entirely. " +
            "Works on both active and previously soft-deleted users. Use with caution."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "User permanently deleted"),
        @ApiResponse(responseCode = "404", description = "User not found (active or deleted)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> hardDeleteUser(
        @Parameter(description = "ID of the user to permanently delete", example = "1") @PathVariable Long id) {
        userService.hardDeleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
