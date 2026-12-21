package com.sreeselvanindustries.projects;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record ProjectSummaryResponse(
            UUID id,
            UUID customerId,
            String customerName,
            String projectCode,
            String projectName,
            String projectType,
            UUID siteAddressId,
            String siteEngineer,
            String sitePhone,
            LocalDate expectedStart,
            LocalDate expectedEnd,
            ProjectStatus status,
            String notes,
            Instant createdAt
    ) {
    }

    public record PublicProjectShowcaseItem(
            UUID id,
            String projectCode,
            String projectName,
            String projectType,
            LocalDate expectedStart,
            LocalDate expectedEnd,
            ProjectStatus status
    ) {
    }

    public record CreateProjectRequest(
            UUID customerId,

            @NotBlank(message = "Project name is required")
            @Size(max = 200)
            String projectName,

            @Size(max = 80)
            String projectType,

            UUID siteAddressId,

            @Size(max = 150)
            String siteEngineer,

            @Size(max = 20)
            String sitePhone,

            LocalDate expectedStart,
            LocalDate expectedEnd,
            String notes
    ) {
    }

    public record UpdateProjectRequest(
            @NotBlank(message = "Project name is required")
            @Size(max = 200)
            String projectName,

            @Size(max = 80)
            String projectType,

            UUID siteAddressId,

            @Size(max = 150)
            String siteEngineer,

            @Size(max = 20)
            String sitePhone,

            LocalDate expectedStart,
            LocalDate expectedEnd,

            @NotNull(message = "Project status is required")
            ProjectStatus status,

            String notes
    ) {
    }
}
