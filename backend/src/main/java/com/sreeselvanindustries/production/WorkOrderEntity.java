package com.sreeselvanindustries.production;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "work_orders")
public class WorkOrderEntity extends BaseEntity {

    @Column(name = "work_order_number", nullable = false, unique = true, length = 50)
    private String workOrderNumber;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "supervisor_id")
    private UUID supervisorId;

    @Column(name = "current_stage", nullable = false, length = 40)
    private String currentStage = "ORDER_CONFIRMED";

    @Column(name = "progress_percent", nullable = false)
    private int progressPercent = 10;

    @Column(name = "planned_start_date")
    private LocalDate plannedStartDate;

    @Column(name = "planned_end_date")
    private LocalDate plannedEndDate;

    @Column(name = "actual_start_at")
    private Instant actualStartAt;

    @Column(name = "actual_end_at")
    private Instant actualEndAt;

    @Column(name = "work_instructions")
    private String workInstructions;

    public String getWorkOrderNumber() { return workOrderNumber; }
    public void setWorkOrderNumber(String workOrderNumber) { this.workOrderNumber = workOrderNumber; }
    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public UUID getSupervisorId() { return supervisorId; }
    public void setSupervisorId(UUID supervisorId) { this.supervisorId = supervisorId; }
    public String getCurrentStage() { return currentStage; }
    public void setCurrentStage(String currentStage) { this.currentStage = currentStage; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public LocalDate getPlannedStartDate() { return plannedStartDate; }
    public void setPlannedStartDate(LocalDate plannedStartDate) { this.plannedStartDate = plannedStartDate; }
    public LocalDate getPlannedEndDate() { return plannedEndDate; }
    public void setPlannedEndDate(LocalDate plannedEndDate) { this.plannedEndDate = plannedEndDate; }
    public Instant getActualStartAt() { return actualStartAt; }
    public void setActualStartAt(Instant actualStartAt) { this.actualStartAt = actualStartAt; }
    public Instant getActualEndAt() { return actualEndAt; }
    public void setActualEndAt(Instant actualEndAt) { this.actualEndAt = actualEndAt; }
    public String getWorkInstructions() { return workInstructions; }
    public void setWorkInstructions(String workInstructions) { this.workInstructions = workInstructions; }
}
