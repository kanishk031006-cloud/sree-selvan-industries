package com.sreeselvanindustries.employees;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public final class EmployeeDtos {

    private EmployeeDtos() {
    }

    public record EmployeeSummaryResponse(
            UUID id,
            UUID userId,
            String employeeCode,
            String fullName,
            String phone,
            String email,
            String designation,
            String department,
            String skillSet,
            LocalDate joiningDate,
            BigDecimal dailyWageRate,
            boolean available,
            boolean active,
            Set<String> roles,
            Instant createdAt
    ) {
    }

    public record CreateEmployeeRequest(
            @NotNull(message = "User ID is required")
            UUID userId,

            @NotBlank(message = "Designation is required")
            @Size(max = 100)
            String designation,

            @NotBlank(message = "Department is required")
            @Size(max = 80)
            String department,

            String skillSet,

            LocalDate joiningDate,

            @DecimalMin(value = "0.00", message = "Daily wage rate cannot be negative")
            BigDecimal dailyWageRate
    ) {
    }

    public record UpdateEmployeeRequest(
            @NotBlank(message = "Designation is required")
            @Size(max = 100)
            String designation,

            @NotBlank(message = "Department is required")
            @Size(max = 80)
            String department,

            String skillSet,

            @DecimalMin(value = "0.00", message = "Daily wage rate cannot be negative")
            BigDecimal dailyWageRate,

            boolean available,
            boolean active
    ) {
    }

    public record UpdateAvailabilityRequest(boolean available) {
    }
}
