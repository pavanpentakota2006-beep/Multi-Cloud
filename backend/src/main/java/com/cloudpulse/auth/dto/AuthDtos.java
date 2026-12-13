package com.cloudpulse.auth.dto;

import com.cloudpulse.auth.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Name is required") String name,
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "Password is required") @Size(min = 8, message = "Password must be at least 8 characters") String password,
            String organizationName
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record UserSummary(
            Long id,
            String name,
            String email,
            Role role,
            Long organizationId,
            String organizationName,
            boolean active,
            Instant createdAt
    ) {}

    public record AuthResponse(
            String token,
            String tokenType,
            UserSummary user
    ) {}

    public record UpdateUserRoleRequest(
            Role role,
            Boolean active
    ) {}
}
