package com.sreeselvanindustries.users;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import com.sreeselvanindustries.users.UserDtos.CreateStaffUserRequest;
import com.sreeselvanindustries.users.UserDtos.RoleMatrixResponse;
import com.sreeselvanindustries.users.UserDtos.UpdateUserRolesRequest;
import com.sreeselvanindustries.users.UserDtos.UpdateUserStatusRequest;
import com.sreeselvanindustries.users.UserDtos.UserSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users & RBAC", description = "Staff provisioning, role assignment, account status, and RBAC permission matrix")
public class UserController {

    private final UserManagementService userManagementService;

    public UserController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Search and paginate user accounts")
    public ResponseEntity<ApiResponse<PageResponse<UserSummaryResponse>>> listUsers(
            @RequestParam(required = false) UserType userType,
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Users retrieved",
                userManagementService.listUsers(userType, activeOnly, search, page, size)
        ));
    }

    @GetMapping("/rbac-matrix")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Retrieve all roles and their assigned permissions")
    public ResponseEntity<ApiResponse<RoleMatrixResponse>> roleMatrix() {
        return ResponseEntity.ok(ApiResponse.ok("RBAC matrix retrieved", userManagementService.getRoleMatrix()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Get a user account by ID")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> getUser(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("User retrieved", userManagementService.getUser(id)));
    }

    @PostMapping("/staff")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Provision a new internal staff account with roles and optional employee profile")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> createStaffUser(
            @Valid @RequestBody CreateStaffUserRequest request
    ) {
        UserSummaryResponse created = userManagementService.createStaffUser(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Staff user provisioned", created));
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Replace roles assigned to a user")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> updateUserRoles(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRolesRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "User roles updated",
                userManagementService.updateUserRoles(id, request, SecurityUtils.requirePrincipal())
        ));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Update user active flag and status")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> updateUserStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "User status updated",
                userManagementService.updateUserStatus(id, request, SecurityUtils.requirePrincipal())
        ));
    }
}
