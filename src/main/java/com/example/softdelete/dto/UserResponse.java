package com.example.softdelete.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Response payload representing a user record")
public class UserResponse {

    @Schema(description = "Unique identifier", example = "1")
    private Long id;

    @Schema(description = "Full name of the user", example = "John Doe")
    private String name;

    @Schema(description = "Email address", example = "john.doe@example.com")
    private String email;

    @Schema(description = "Department the user belongs to", example = "Engineering")
    private String department;

    @Schema(description = "Role or job title", example = "Software Engineer")
    private String role;

    @Schema(description = "Timestamp when the record was created")
    private LocalDateTime createdAt;

    @Schema(description = "Timestamp of the last update")
    private LocalDateTime updatedAt;

    @Schema(description = "Timestamp when the user was soft-deleted. Null means the user is active.")
    private LocalDateTime deletedAt;

    @Schema(description = "True if the user has been soft-deleted, false if active")
    private boolean deleted;
}
