package com.sreeselvanindustries.projects;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.projects.ProjectDtos.CreateProjectRequest;
import com.sreeselvanindustries.projects.ProjectDtos.ProjectSummaryResponse;
import com.sreeselvanindustries.projects.ProjectDtos.PublicProjectShowcaseItem;
import com.sreeselvanindustries.projects.ProjectDtos.UpdateProjectRequest;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Projects", description = "Contractor and engineer multi-project site workspaces")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/showcase")
    @Operation(summary = "List completed fabrication projects for public showcase")
    public ResponseEntity<ApiResponse<List<PublicProjectShowcaseItem>>> publicShowcase(
            @RequestParam(defaultValue = "12") int limit
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Completed projects showcase retrieved",
                projectService.listPublicShowcase(limit)
        ));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Search and paginate customer projects")
    public ResponseEntity<ApiResponse<PageResponse<ProjectSummaryResponse>>> listProjects(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Projects retrieved",
                projectService.listProjects(customerId, status, search, page, size, SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Get project details by ID")
    public ResponseEntity<ApiResponse<ProjectSummaryResponse>> getProject(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Project retrieved",
                projectService.getProject(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Create a new project workspace")
    public ResponseEntity<ApiResponse<ProjectSummaryResponse>> createProject(
            @Valid @RequestBody CreateProjectRequest request
    ) {
        ProjectSummaryResponse created = projectService.createProject(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Project created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Update a project workspace")
    public ResponseEntity<ApiResponse<ProjectSummaryResponse>> updateProject(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Project updated",
                projectService.updateProject(id, request, SecurityUtils.requirePrincipal())
        ));
    }
}
