package com.sreeselvanindustries.system;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import com.sreeselvanindustries.system.SystemService.SettingItemResponse;
import com.sreeselvanindustries.system.SystemService.UpdateSettingRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
@Tag(name = "System", description = "Platform health checks, database verification, and public configuration")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/health")
    @Operation(summary = "Check live backend and PostgreSQL database connectivity")
    public ResponseEntity<ApiResponse<SystemHealthResponse>> health() {
        return ResponseEntity.ok(ApiResponse.ok("System health retrieved", systemService.getHealthStatus()));
    }

    @GetMapping("/public-info")
    @Operation(summary = "Fetch database-backed official company metadata and public platform status")
    public ResponseEntity<ApiResponse<SystemPublicInfoResponse>> publicInfo() {
        return ResponseEntity.ok(ApiResponse.ok("Public platform metadata retrieved", systemService.getPublicInfo()));
    }

    @GetMapping("/settings")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "List all configurable system settings")
    public ResponseEntity<ApiResponse<List<SettingItemResponse>>> listSettings() {
        return ResponseEntity.ok(ApiResponse.ok("System settings retrieved", systemService.listAllSettings()));
    }

    @PutMapping("/settings")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Update a configurable system setting")
    public ResponseEntity<ApiResponse<SettingItemResponse>> updateSetting(@RequestBody UpdateSettingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "System setting updated",
                systemService.updateSetting(request, SecurityUtils.requirePrincipal())
        ));
    }
}
