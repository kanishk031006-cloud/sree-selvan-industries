package com.sreeselvanindustries.production;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.production.ProductionDtos.AssignEmployeeRequest;
import com.sreeselvanindustries.production.ProductionDtos.CreateTaskRequest;
import com.sreeselvanindustries.production.ProductionDtos.CreateWorkUpdateRequest;
import com.sreeselvanindustries.production.ProductionDtos.ProductionTaskResponse;
import com.sreeselvanindustries.production.ProductionDtos.QualityInspectionResponse;
import com.sreeselvanindustries.production.ProductionDtos.RecordQcRequest;
import com.sreeselvanindustries.production.ProductionDtos.UpdateTaskStatusRequest;
import com.sreeselvanindustries.production.ProductionDtos.WorkOrderResponse;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/production")
@Tag(name = "Production Tracking", description = "8-stage work orders, task assignments, employee progress logs, and quality inspections")
public class ProductionController {

    private final ProductionService productionService;

    public ProductionController(ProductionService productionService) {
        this.productionService = productionService;
    }

    @GetMapping("/work-orders")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','STOREKEEPER','PRODUCTION_SUPERVISOR','SUPERVISOR','EMPLOYEE','CUSTOMER')")
    @Operation(summary = "List work orders visible to the current role")
    public ResponseEntity<ApiResponse<List<WorkOrderResponse>>> listWorkOrders() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Work orders retrieved",
                productionService.listWorkOrders(SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/my-tasks")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR','EMPLOYEE')")
    @Operation(summary = "List production tasks assigned to the logged-in employee")
    public ResponseEntity<ApiResponse<List<ProductionTaskResponse>>> myTasks() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Assigned tasks retrieved",
                productionService.listMyTasks(SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/work-orders/{id}/tasks")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Add a production task to a work order")
    public ResponseEntity<ApiResponse<ProductionTaskResponse>> addTask(
            @PathVariable UUID id,
            @Valid @RequestBody CreateTaskRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Production task added", productionService.addTask(id, request, SecurityUtils.requirePrincipal())));
    }

    @PostMapping("/tasks/{taskId}/assign")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Assign a workshop employee to a production task")
    public ResponseEntity<ApiResponse<ProductionTaskResponse>> assignEmployee(
            @PathVariable UUID taskId,
            @Valid @RequestBody AssignEmployeeRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Employee assigned to task",
                productionService.assignEmployee(taskId, request, SecurityUtils.requirePrincipal())
        ));
    }

    @PatchMapping("/tasks/{taskId}/status")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR','EMPLOYEE')")
    @Operation(summary = "Update task execution status (PENDING, IN_PROGRESS, BLOCKED, COMPLETED)")
    public ResponseEntity<ApiResponse<ProductionTaskResponse>> updateTaskStatus(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Task status updated",
                productionService.updateTaskStatus(taskId, request.status(), SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/work-orders/{id}/updates")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR','EMPLOYEE')")
    @Operation(summary = "Advance work order stage and log progress update")
    public ResponseEntity<ApiResponse<WorkOrderResponse>> postUpdate(
            @PathVariable UUID id,
            @Valid @RequestBody CreateWorkUpdateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Production update recorded", productionService.postWorkUpdate(id, request, SecurityUtils.requirePrincipal())));
    }

    @PostMapping("/work-orders/{id}/qc")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Record quality control inspection result for a work order")
    public ResponseEntity<ApiResponse<QualityInspectionResponse>> recordQc(
            @PathVariable UUID id,
            @Valid @RequestBody RecordQcRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Quality inspection recorded", productionService.recordQc(id, request, SecurityUtils.requirePrincipal())));
    }
}
