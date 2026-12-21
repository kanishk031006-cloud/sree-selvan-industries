package com.sreeselvanindustries.users;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public record RoleSummary(
            UUID id,
            String code,
            String name,
            String description,
            boolean isSystem,
            Set<String> permissions
    ) {
    }

    public record PermissionSummary(
            UUID id,
            String code,
            String module,
            String description
    ) {
    }

    public record UserSummaryResponse(
            UUID id,
            String fullName,
            String email,
            String phone,
            UserType userType,
            UserStatus status,
            boolean active,
            boolean phoneVerified,
            Instant lastLoginAt,
            Instant createdAt,
            Set<String> roles,
            UUID employeeId,
            String employeeCode,
            UUID customerId
    ) {
    }

    public record CreateStaffUserRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 150)
            String fullName,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^[0-9+\\-\\s()]{10,18}$", message = "Enter a valid phone number")
            String phone,

            @Email(message = "Enter a valid email address")
            @Size(max = 255)
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be 8–100 characters")
            String password,

            @NotEmpty(message = "At least one role is required")
            Set<String> roleCodes,

            boolean createEmployeeProfile,

            @Size(max = 100)
            String designation,

            @Size(max = 80)
            String department,

            String skillSet,

            LocalDate joiningDate,

            @DecimalMin(value = "0.00", message = "Daily wage rate cannot be negative")
            BigDecimal dailyWageRate
    ) {
    }

    public record UpdateUserRolesRequest(
            @NotEmpty(message = "At least one role is required")
            Set<String> roleCodes
    ) {
    }

    public record UpdateUserStatusRequest(
            @NotNull(message = "Status is required")
            UserStatus status,
            boolean active
    ) {
    }

    public record RoleMatrixResponse(
            List<RoleSummary> roles,
            List<PermissionSummary> permissions
    ) {
    }
}
