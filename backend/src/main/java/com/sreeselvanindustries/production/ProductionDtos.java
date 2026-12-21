package com.sreeselvanindustries.production;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ProductionDtos {

    private ProductionDtos() {
    }

    public record CreateTaskRequest(
            @NotBlank String stageName,
            @NotBlank String taskTitle,
            String taskDescription,
            int sequenceOrder,
            LocalDate plannedEndDate
    ) {
    }

    public record AssignEmployeeRequest(
            @NotNull UUID employeeId,
            String notes
    ) {
    }

    public record UpdateTaskStatusRequest(
            @NotBlank String status
    ) {
    }

    public record CreateWorkUpdateRequest(
            UUID taskId,
            @NotBlank String stageName,
            @Min(0) @Max(100) Integer progressPct,
            @NotBlank String notes
    ) {
    }

    public record RecordQcRequest(
            @NotBlank String result,
            String remarks,
            Map<String, Object> checklist
    ) {
    }

    public record ProductionTaskResponse(
            UUID id,
            UUID workOrderId,
            String workOrderNumber,
            String orderNumber,
            String stageName,
            String taskTitle,
            String taskDescription,
            int sequenceOrder,
            String status,
            LocalDate plannedEndDate,
            Instant actualCompletedAt,
            UUID assignedEmployeeId,
            String assignedEmployeeName,
            String assignedEmployeeCode
    ) {
    }

    public record WorkUpdateResponse(
            UUID id,
            UUID workOrderId,
            UUID taskId,
            String stageName,
            Integer progressPct,
            String notes,
            UUID updatedBy,
            Instant createdAt
    ) {
    }

    public record QualityInspectionResponse(
            UUID id,
            UUID workOrderId,
            UUID inspectorId,
            String inspectorName,
            String result,
            String remarks,
            Instant inspectedAt
    ) {
    }

    public record WorkOrderResponse(
            UUID id,
            String workOrderNumber,
            UUID orderId,
            String orderNumber,
            UUID customerId,
            String customerName,
            String currentStage,
            int progressPercent,
            LocalDate plannedStartDate,
            LocalDate plannedEndDate,
            String workInstructions,
            Instant createdAt,
            List<ProductionTaskResponse> tasks,
            List<WorkUpdateResponse> updates,
            List<QualityInspectionResponse> inspections
    ) {
    }
}
