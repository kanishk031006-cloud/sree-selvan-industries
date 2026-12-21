package com.sreeselvanindustries.employees;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.employees.EmployeeDtos.CreateEmployeeRequest;
import com.sreeselvanindustries.employees.EmployeeDtos.EmployeeSummaryResponse;
import com.sreeselvanindustries.employees.EmployeeDtos.UpdateAvailabilityRequest;
import com.sreeselvanindustries.employees.EmployeeDtos.UpdateEmployeeRequest;
import com.sreeselvanindustries.security.SecurityUtils;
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
@RequestMapping("/api/v1/employees")
@Tag(name = "Employees", description = "Workshop staff profiles, skills, departments, and availability")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Search and paginate employee profiles")
    public ResponseEntity<ApiResponse<PageResponse<EmployeeSummaryResponse>>> listEmployees(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Employees retrieved",
                employeeService.listEmployees(department, availableOnly, search, page, size)
        ));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get the authenticated employee's own profile")
    public ResponseEntity<ApiResponse<EmployeeSummaryResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Employee profile retrieved",
                employeeService.getMyProfile(SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get an employee profile by ID")
    public ResponseEntity<ApiResponse<EmployeeSummaryResponse>> getEmployee(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Employee retrieved",
                employeeService.getEmployee(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Create an employee profile for an existing internal user")
    public ResponseEntity<ApiResponse<EmployeeSummaryResponse>> createEmployee(
            @Valid @RequestBody CreateEmployeeRequest request
    ) {
        EmployeeSummaryResponse created = employeeService.createEmployee(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Employee profile created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Update an employee profile")
    public ResponseEntity<ApiResponse<EmployeeSummaryResponse>> updateEmployee(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateEmployeeRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Employee profile updated",
                employeeService.updateEmployee(id, request, SecurityUtils.requirePrincipal())
        ));
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Toggle an employee's workshop availability")
    public ResponseEntity<ApiResponse<EmployeeSummaryResponse>> updateAvailability(
            @PathVariable UUID id,
            @RequestBody UpdateAvailabilityRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Employee availability updated",
                employeeService.updateAvailability(id, request.available(), SecurityUtils.requirePrincipal())
        ));
    }
}
