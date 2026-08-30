package com.pedidosagua.backend.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public class UserDtos {

    public record UserResponse(
            Long id,
            String name,
            String email,
            UserRole role,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 8, max = 120) String password,
            @NotNull UserRole role,
            boolean active
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 160) String email,
            @NotNull UserRole role,
            boolean active
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Size(min = 8, max = 120) String password
    ) {
    }
}
